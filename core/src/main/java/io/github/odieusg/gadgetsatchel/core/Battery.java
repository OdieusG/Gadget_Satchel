package io.github.odieusg.gadgetsatchel.core;

/**
 * The detector's battery, counted in ticks of holding. The item bar shows it as damage out of
 * {@link #BAR_MAX}; the bar only changes when its width (13 pixels) would change, so the item
 * isn't re-sent to the player every tick.
 */
public final class Battery {
    public static final int BAR_MAX = 1000;

    private Battery() {
    }

    public static long capacity(int batterySeconds) {
        return batterySeconds * 20L;
    }

    /** Damage to show for {@code charge} ticks left out of {@code capacity}. */
    public static int damage(long charge, long capacity) {
        if (capacity <= 0) {
            return BAR_MAX;
        }
        long clamped = Math.max(0, Math.min(capacity, charge));
        // Round so the damage only takes 14 values (one per bar width), and never shows full
        // damage while some charge is left (the bar would vanish).
        int step = (int) Math.ceil(clamped * 13.0 / capacity);
        if (step <= 0) {
            return BAR_MAX - 1;
        }
        return (int) Math.round(BAR_MAX - step * (BAR_MAX / 13.0));
    }

    /** Charge after adding {@code percent} of a full battery. */
    public static long add(long charge, long capacity, int percent) {
        return Math.min(capacity, Math.max(0, charge) + capacity * percent / 100);
    }
}
