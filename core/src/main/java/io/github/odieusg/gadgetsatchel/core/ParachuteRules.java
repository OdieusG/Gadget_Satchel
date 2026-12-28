package io.github.odieusg.gadgetsatchel.core;

/** When a parachute opens and closes. Kept free of game code so it can be unit tested. */
public final class ParachuteRules {
    private ParachuteRules() {
    }

    /** The player's state for one tick. */
    public record Situation(
            boolean airborne,
            boolean inWater,
            boolean flying,
            float fallDistance,
            double verticalSpeed,
            boolean openKeyDown,
            boolean openKeyWasDown,
            boolean autoOpen
    ) {
    }

    public enum Action {
        NONE,
        OPEN_AUTO,
        OPEN_MANUAL,
        CLOSE
    }

    /**
     * What to do this tick. {@code open} is whether the parachute is open now.
     * Opening by key needs a fresh press while already falling (holding jump from the
     * ground does nothing).
     */
    public static Action decide(boolean open, Situation now, ParachuteSettings settings) {
        if (open) {
            return !now.airborne() || now.inWater() || now.flying() ? Action.CLOSE : Action.NONE;
        }
        if (!now.airborne() || now.inWater() || now.flying()) {
            return Action.NONE;
        }
        if (now.autoOpen() && now.fallDistance() > settings.autoOpenFallBlocks()) {
            return Action.OPEN_AUTO;
        }
        boolean freshPress = now.openKeyDown() && !now.openKeyWasDown();
        if (settings.manualOpen() && freshPress && now.verticalSpeed() < 0 && now.fallDistance() > 0.5f) {
            return Action.OPEN_MANUAL;
        }
        return Action.NONE;
    }

    /**
     * New sideways speed: eases toward {@code steer} blocks per tick in the looking direction.
     * Returns {x, z}.
     */
    public static double[] steer(double vx, double vz, float yawDegrees, double steer) {
        double yaw = Math.toRadians(yawDegrees);
        double tx = -Math.sin(yaw) * steer;
        double tz = Math.cos(yaw) * steer;
        return new double[] {vx + (tx - vx) * 0.25, vz + (tz - vz) * 0.25};
    }

    /** How far past the fall speed the player may drift before the server pulls them back (the client keeps adding gravity). */
    public static final double FALL_SPEED_SLACK = 0.02;

    /**
     * Holds an open parachute to the fall speed. {@code dy} is how far the player moved down since the
     * last tick (negative when falling). Returns the vertical speed to set, or NaN to leave it alone.
     */
    public static double brake(double dy, double fallSpeed) {
        return dy < -(fallSpeed + FALL_SPEED_SLACK) ? -fallSpeed : Double.NaN;
    }
}
