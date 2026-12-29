package io.github.odieusg.gadgetsatchel.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JetpackRulesTest {
    @Test
    void climbSpeedsUpToTheCap() {
        assertEquals(0.12, JetpackRules.climb(0.0, 0.12, 0.5), 1e-9);
        assertEquals(0.5, JetpackRules.climb(0.45, 0.12, 0.5), 1e-9);
        // Falling fast: one tick of thrust only slows the fall.
        assertTrue(JetpackRules.climb(-1.0, 0.12, 0.5) < 0);
    }

    @Test
    void forwardFollowsTheLook() {
        // Yaw 0 looks toward +z in Minecraft.
        double[] v = {0, 0};
        for (int i = 0; i < 60; i++) {
            v = JetpackRules.steer(v[0], v[1], 0f, 1, 0, 0.5);
        }
        assertEquals(0.0, v[0], 1e-6);
        assertEquals(0.5, v[1], 1e-3);
        // Strafing left at yaw 0 goes toward +x.
        double[] left = JetpackRules.steer(0, 0, 0f, 0, 1, 0.5);
        assertTrue(left[0] > 0);
        // No key: slows down.
        double[] coast = JetpackRules.steer(0.5, 0, 0f, 0, 0, 0.5);
        assertTrue(coast[0] < 0.5 && coast[0] > 0);
    }

    @Test
    void chestplateNames() {
        assertEquals(" with Jetpack and Parachute", JetpackRules.chestplateSuffix(true, true));
        assertEquals(" with Jetpack", JetpackRules.chestplateSuffix(true, false));
        assertEquals(" with Parachute", JetpackRules.chestplateSuffix(false, true));
        assertEquals("", JetpackRules.chestplateSuffix(false, false));
    }
}
