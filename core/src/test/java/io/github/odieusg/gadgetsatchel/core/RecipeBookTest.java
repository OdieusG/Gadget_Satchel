package io.github.odieusg.gadgetsatchel.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeBookTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void everyItemIsInTheBookByDefaultAndLeavesWhenItsRecipeIsOff() throws Exception {
        ConfigManager config = new ConfigManager(temporaryDirectory.resolve("config.toml"));
        config.loadOrCreate();
        Map<String, Boolean> entries = RecipeBook.entries(config);
        assertEquals(25, entries.size());
        assertTrue(entries.values().stream().allMatch(Boolean::booleanValue));
        assertFalse(entries.containsKey("ore_detector_refill_block"));

        config.set("grappling_hook.recipe", "false");
        entries = RecipeBook.entries(config);
        assertFalse(entries.get("grappling_hook"));
        assertTrue(entries.get("parachute"));
    }
}
