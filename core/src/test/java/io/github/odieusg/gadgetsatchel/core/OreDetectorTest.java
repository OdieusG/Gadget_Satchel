package io.github.odieusg.gadgetsatchel.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreDetectorTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void defaultOrderPutsAncientDebrisFirstAndCoalLast() {
        OreList ores = OreList.parse(OreDetectorSettings.DEFAULT_ORES);
        assertEquals(0, ores.rank("minecraft:ancient_debris"));
        assertTrue(ores.rank("minecraft:diamond_ore") < ores.rank("minecraft:emerald_ore"));
        assertTrue(ores.rank("minecraft:emerald_ore") < ores.rank("minecraft:gold_ore"));
        assertEquals(OreDetectorSettings.DEFAULT_ORES.size() - 1, ores.rank("minecraft:deepslate_coal_ore"));
        assertEquals(-1, ores.rank("minecraft:stone"));
        assertEquals(0x4AEDD9, ores.color("minecraft:deepslate_diamond_ore"));
    }

    @Test
    void mostValuableOreWins() {
        OreList ores = OreList.parse(OreDetectorSettings.DEFAULT_ORES);
        assertEquals("minecraft:diamond_ore",
                ores.best(List.of("minecraft:coal_ore", "minecraft:stone", "minecraft:diamond_ore", "minecraft:iron_ore")));
        assertNull(ores.best(List.of("minecraft:stone", "minecraft:dirt")));
    }

    @Test
    void adminCanReorderAndRecolourOres() throws Exception {
        ConfigManager config = new ConfigManager(temporaryDirectory.resolve("config.toml"));
        config.loadOrCreate();
        config.set("ore_detector.ores", "[\"minecraft:coal_ore=#000001\", \"minecraft:diamond_ore=#00FF00\"]");
        OreList ores = new OreDetectorSettings(config).ores();
        assertEquals("minecraft:coal_ore", ores.best(List.of("minecraft:diamond_ore", "minecraft:coal_ore")));
        assertEquals(0x00FF00, ores.color("minecraft:diamond_ore"));
        assertFalse(ores.contains("minecraft:gold_ore"));
        assertThrows(ConfigException.class, () -> config.set("ore_detector.ores", "[\"diamond\"]"));
    }

    @Test
    void beamIsThreeWideAndThreeTallStraightAhead() {
        // Looking south (yaw 0) along +z from the middle of block (0, 64, 0).
        List<int[]> blocks = Beam.positions(0.5, 64.5, 0.5, 0f, 0f, 4);
        for (int[] b : blocks) {
            assertTrue(b[0] >= -1 && b[0] <= 1, "x within the 3-wide beam");
            assertTrue(b[1] >= 63 && b[1] <= 65, "y within the 3-tall beam");
            assertTrue(b[2] >= 1 && b[2] <= 4, "z ahead of the player");
        }
        assertEquals(3 * 3 * 4, blocks.size());
    }

    @Test
    void beamPointsDownWhenLookingDown() {
        List<int[]> blocks = Beam.positions(0.5, 64.5, 0.5, 0f, 90f, 5);
        int[] last = blocks.get(blocks.size() - 1);
        assertTrue(last[1] <= 60);
    }

    @Test
    void batteryBarOnlyChangesThirteenTimes() {
        long capacity = Battery.capacity(600);
        assertEquals(12000, capacity);
        java.util.Set<Integer> values = new java.util.HashSet<>();
        for (long charge = 0; charge <= capacity; charge += 7) {
            values.add(Battery.damage(charge, capacity));
        }
        assertTrue(values.size() <= 14);
        assertEquals(0, Battery.damage(capacity, capacity));
        assertTrue(Battery.damage(1, capacity) < Battery.BAR_MAX, "a little charge still shows a bar");
        assertEquals(Battery.BAR_MAX - 1, Battery.damage(0, capacity));
    }

    @Test
    void redstoneAddsAQuarterAndNeverOverfills() {
        long capacity = 12000;
        assertEquals(3000, Battery.add(0, capacity, 25));
        assertEquals(capacity, Battery.add(11000, capacity, 25));
    }
}
