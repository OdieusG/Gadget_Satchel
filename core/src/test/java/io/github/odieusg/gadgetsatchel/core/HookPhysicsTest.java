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
        assertTrue(HookPhysics.arrived(new double[] {0, 41, 0}, new double[] {0, 40, 0}, HookPhysics.Mode.LOWER, true, 3));
        assertFalse(HookPhysics.arrived(new double[] {0, 50, 0}, new double[] {0, 40, 0}, HookPhysics.Mode.LOWER, false, 3));
        // Standing on the pillar you threw from doesn't count as arriving.
        assertFalse(HookPhysics.arrived(new double[] {0, 70, 0}, new double[] {3, 40, 0}, HookPhysics.Mode.LOWER, true, 1));
    }

    @Test
    void hangingUnderTheCeilingCountsAsArrived() {
        // Hook caught the underside of a block at y 11.85; the player's feet are at 10.2.
        assertTrue(HookPhysics.arrived(new double[] {0, 10.2, 0}, new double[] {0, 11.85, 0}, HookPhysics.Mode.PULL, false, 12));
        assertTrue(HookPhysics.stillThisTick(new double[] {0, 10.2, 0}, new double[] {0, 10.2, 0}));
        assertFalse(HookPhysics.stillThisTick(new double[] {0, 10.2, 0}, new double[] {0, 9.5, 0}));
        assertTrue(HookPhysics.stuck(HookPhysics.STUCK_TICKS, 12));
    }

    @Test
    void oneLatePositionIsNotStuck() {
        // The server saw no movement for one tick while the player was still being pulled along.
        assertFalse(HookPhysics.stuck(1, 12));
        assertFalse(HookPhysics.stuck(HookPhysics.STUCK_TICKS - 1, 30));
        assertFalse(HookPhysics.stuck(HookPhysics.STUCK_TICKS, 5));
    }

    @Test
    void yankPullsTheMobTowardTheThrower() {
        double[] v = HookPhysics.yank(new double[] {10, 64, 0}, new double[] {0, 64, 0}, 1.2);
        assertTrue(v[0] < 0);
        assertTrue(v[1] > 0, "a little lift so the mob doesn't drag on the ground");
    }
}
