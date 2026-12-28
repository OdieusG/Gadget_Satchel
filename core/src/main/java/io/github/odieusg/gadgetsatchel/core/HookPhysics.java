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

    /** True once the player has reached the anchor (or is standing on the ground below it while lowering). */
    public static boolean arrived(double[] player, double[] anchor, Mode mode, boolean onGround) {
        if (mode == Mode.LOWER) {
            return onGround;
        }
        double dx = anchor[0] - player[0];
        double dy = anchor[1] - player[1];
        double dz = anchor[2] - player[2];
        return dx * dx + dy * dy + dz * dz < 1.6 * 1.6;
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
