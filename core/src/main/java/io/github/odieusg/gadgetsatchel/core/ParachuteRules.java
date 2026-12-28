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
}
