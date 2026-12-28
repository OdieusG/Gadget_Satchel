package io.github.odieusg.gadgetsatchel.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HookPhysicsTest {
    @Test
    void aimingUpOrAheadPullsAimingDownLowers() {
        double[] feet = {0, 64, 0};
        assertEquals(HookPhysics.Mode.PULL, HookPhysics.mode(feet, new double[] {0, 80, 0}));
        assertEquals(HookPhysics.Mode.PULL, HookPhysics.mode(feet, new double[] {10, 64, 0}));
        assertEquals(HookPhysics.Mode.LOWER, HookPhysics.mode(feet, new double[] {0, 40, 0}));
    }

    @Test
    void pullHeadsToTheAnchorAndSlowsAtTheEnd() {
        double[] v = HookPhysics.pull(new double[] {0, 64, 0}, new double[] {0, 74, 0}, 0.9);
        assertEquals(0.9, v[1], 1e-9);
        double[] near = HookPhysics.pull(new double[] {0, 64, 0}, new double[] {0, 64.5, 0}, 0.9);
        assertTrue(near[1] < 0.9 && near[1] > 0);
    }

    @Test
    void loweringSinksSlowlyAndStopsOnTheGround() {
        double[] v = HookPhysics.lower(new double[] {0, 64, 0}, new double[] {2, 40, 0}, 0.35);
        assertEquals(-0.35, v[1], 1e-9);
        assertTrue(v[0] > 0);
        assertTrue(HookPhysics.arrived(new double[] {0, 41, 0}, new double[] {0, 40, 0}, HookPhysics.Mode.LOWER, true));
        assertFalse(HookPhysics.arrived(new double[] {0, 50, 0}, new double[] {0, 40, 0}, HookPhysics.Mode.LOWER, false));
    }

    @Test
    void yankPullsTheMobTowardTheThrower() {
        double[] v = HookPhysics.yank(new double[] {10, 64, 0}, new double[] {0, 64, 0}, 1.2);
        assertTrue(v[0] < 0);
        assertTrue(v[1] > 0, "a little lift so the mob doesn't drag on the ground");
    }
}
