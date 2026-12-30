package io.github.odieusg.gadgetsatchel.core;

/** The rope's pull, free of game code so it can be tested. Vectors are double[3]. */
public final class HookPhysics {
    private HookPhysics() {
    }

    public enum Mode {
        /** The hook is above or level: pull the player to it. */
        PULL,
        /** The hook caught below the player: let them down slowly. */
        LOWER
    }

    /** Below means the anchor is more than 2 blocks under the player's feet. */
    public static Mode mode(double[] feet, double[] anchor) {
        return anchor[1] < feet[1] - 2.0 ? Mode.LOWER : Mode.PULL;
    }

    /** Velocity that moves the player toward the anchor at {@code speed}, slowing at the end. */
    public static double[] pull(double[] player, double[] anchor, double speed) {
        double dx = anchor[0] - player[0];
        double dy = anchor[1] - player[1];
        double dz = anchor[2] - player[2];
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < 1e-6) {
            return new double[] {0, 0, 0};
        }
        double s = Math.min(speed, distance * 0.6 + 0.08);
        return new double[] {dx / distance * s, dy / distance * s, dz / distance * s};
    }

    /** Velocity while being let down: drift over the anchor, sink at {@code speed}. */
    public static double[] lower(double[] player, double[] anchor, double speed) {
        double dx = anchor[0] - player[0];
        double dz = anchor[2] - player[2];
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double h = Math.min(0.3, horizontal * 0.3);
        double hx = horizontal < 1e-6 ? 0 : dx / horizontal * h;
        double hz = horizontal < 1e-6 ? 0 : dz / horizontal * h;
        return new double[] {hx, -speed, hz};
    }

    /**
     * True once the player has reached the anchor. While lowering that's standing on the ground
     * near the anchor's height, or stuck on the ground for a second (a ledge in the way).
     */
    public static boolean arrived(double[] player, double[] anchor, Mode mode, boolean onGround, int ticks) {
        if (mode == Mode.LOWER) {
            return onGround && (player[1] - anchor[1] < 2.5 || ticks > 20);
        }
        // Measured from the middle of the body, so hanging under a ceiling counts as there.
        double dx = anchor[0] - player[0];
        double dy = anchor[1] - (player[1] + 0.9);
        double dz = anchor[2] - player[2];
        return dx * dx + dy * dy + dz * dz < 1.6 * 1.6;
    }

    /**
     * Ticks in a row the player has to stay put before the rope counts as stuck. A moving player's
     * position can reach the server a tick late (often on Minecraft 26.4), which looks like one
     * still tick, so a single still tick isn't enough.
     */
    public static final int STUCK_TICKS = 5;

    /** True when the player hasn't moved since the last tick. */
    public static boolean stillThisTick(double[] player, double[] before) {
        if (before == null) {
            return false;
        }
        double dx = player[0] - before[0];
        double dy = player[1] - before[1];
        double dz = player[2] - before[2];
        return dx * dx + dy * dy + dz * dz < 0.02 * 0.02;
    }

    /** True when the rope has been pulling for a while but the player has stopped moving (something's in the way). */
    public static boolean stuck(int stillTicks, int ticks) {
        return ticks >= 10 && stillTicks >= STUCK_TICKS;
    }

    /** Velocity given to a hooked mob, toward the thrower. */
    public static double[] yank(double[] mob, double[] thrower, double strength) {
        double dx = thrower[0] - mob[0];
        double dy = thrower[1] - mob[1];
        double dz = thrower[2] - mob[2];
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < 1e-6) {
            return new double[] {0, 0, 0};
        }
        double factor = strength * Math.min(1.0, distance / 8.0);
        return new double[] {dx / distance * factor, dy / distance * factor * 0.5 + 0.25 * strength, dz / distance * factor};
    }
}
