package io.github.odieusg.gadgetsatchel.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParachuteRulesTest {
    @TempDir
    Path temporaryDirectory;

    private ParachuteSettings settings() {
        ConfigManager config = new ConfigManager(temporaryDirectory.resolve("config.toml"));
        config.loadOrCreate();
        return new ParachuteSettings(config);
    }

    private static ParachuteRules.Situation falling(float distance, boolean key, boolean keyBefore, boolean auto) {
        return new ParachuteRules.Situation(true, false, false, distance, -0.5, key, keyBefore, auto);
    }

    @Test
    void opensByItselfOnlyAfterMoreThanFiveBlocks() {
        ParachuteSettings settings = settings();
        assertEquals(ParachuteRules.Action.NONE, ParachuteRules.decide(false, falling(5.0f, false, false, true), settings));
        assertEquals(ParachuteRules.Action.OPEN_AUTO, ParachuteRules.decide(false, falling(5.1f, false, false, true), settings));
        assertEquals(ParachuteRules.Action.NONE, ParachuteRules.decide(false, falling(30f, false, false, false), settings));
    }

    @Test
    void aFreshJumpMidAirOpensItEarly() {
        ParachuteSettings settings = settings();
        assertEquals(ParachuteRules.Action.OPEN_MANUAL, ParachuteRules.decide(false, falling(2f, true, false, false), settings));
        // Holding jump from the ground doesn't count.
        assertEquals(ParachuteRules.Action.NONE, ParachuteRules.decide(false, falling(2f, true, true, false), settings));
        // Not while going up.
        var rising = new ParachuteRules.Situation(true, false, false, 1f, 0.3, true, false, false);
        assertEquals(ParachuteRules.Action.NONE, ParachuteRules.decide(false, rising, settings));
    }

    @Test
    void closesOnLandingWaterOrFlying() {
        ParachuteSettings settings = settings();
        var landed = new ParachuteRules.Situation(false, false, false, 0f, 0, false, false, true);
        var water = new ParachuteRules.Situation(true, true, false, 0f, -0.1, false, false, true);
        var elytra = new ParachuteRules.Situation(true, false, true, 0f, -0.1, false, false, true);
        assertEquals(ParachuteRules.Action.CLOSE, ParachuteRules.decide(true, landed, settings));
        assertEquals(ParachuteRules.Action.CLOSE, ParachuteRules.decide(true, water, settings));
        assertEquals(ParachuteRules.Action.CLOSE, ParachuteRules.decide(true, elytra, settings));
        assertEquals(ParachuteRules.Action.NONE, ParachuteRules.decide(true, falling(0f, false, false, true), settings));
    }

    @Test
    void steeringEasesTowardTheLookDirection() {
        double[] v = ParachuteRules.steer(0, 0, 0f, 0.4);
        assertEquals(0.0, v[0], 1e-9);
        assertTrue(v[1] > 0, "yaw 0 is south (+z)");
        double[] east = ParachuteRules.steer(0, 0, -90f, 0.4);
        assertTrue(east[0] > 0);
    }

    @Test
    void usesLineReadsNaturally() {
        assertEquals("Parachute: 1 use left", ParachuteSettings.usesLine(1));
        assertEquals("Parachute: 5 uses left", ParachuteSettings.usesLine(5));
    }

    @Test
    void brakeHoldsTheFallSpeed() {
        // Falling 0.5 blocks a tick with a 0.1 limit: slowed to 0.1.
        assertEquals(-0.1, ParachuteRules.brake(-0.5, 0.1), 1e-9);
        // Within the slack, or going up: left alone.
        assertTrue(Double.isNaN(ParachuteRules.brake(-0.11, 0.1)));
        assertTrue(Double.isNaN(ParachuteRules.brake(0.2, 0.1)));
    }
}
