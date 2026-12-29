package io.github.odieusg.gadgetsatchel.core;

/** Jetpack movement and naming, kept free of game code so it can be unit tested. */
public final class JetpackRules {
    private JetpackRules() {
    }

    /**
     * Upward speed for the next tick: {@code measuredDy} (how far the player really rose last tick)
     * plus {@code acceleration}, capped at {@code climb}. A player falling fast is slowed at most
     * by {@code acceleration} plus gravity each tick, like a real thrust.
     */
    public static double climb(double measuredDy, double acceleration, double climb) {
        return Math.min(measuredDy + acceleration, climb);
    }

    /**
     * New sideways speed while flying, {x, z}. {@code forward} and {@code strafe} are -1, 0 or 1
     * (strafe 1 is left, like Minecraft). Eases toward {@code speed} in the held direction, and
     * slows down when no key is held.
     */
    public static double[] steer(double vx, double vz, float yawDegrees, int forward, int strafe, double speed) {
        double yaw = Math.toRadians(yawDegrees);
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        double dx = strafe * cos - forward * sin;
        double dz = forward * cos + strafe * sin;
        double length = Math.sqrt(dx * dx + dz * dz);
        double tx = 0;
        double tz = 0;
        if (length > 0 && speed > 0) {
            tx = dx / length * speed;
            tz = dz / length * speed;
        }
        double ease = length > 0 ? 0.25 : 0.1;
        return new double[] {vx + (tx - vx) * ease, vz + (tz - vz) * ease};
    }

    /** Text after a chestplate's own name for the gadgets fitted to it ("" for none). */
    public static String chestplateSuffix(boolean jetpack, boolean parachute) {
        if (jetpack && parachute) {
            return " with Jetpack and Parachute";
        }
        if (jetpack) {
            return " with Jetpack";
        }
        return parachute ? ParachuteSettings.NAME_SUFFIX : "";
    }
}
