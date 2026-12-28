package io.github.odieusg.gadgetsatchel.core;

/** [parachute] */
public record ParachuteSettings(ConfigManager config) {
    public static final String SECTION = "parachute";
    public static final FeatureSettings DEFINITION = builder -> builder.section(SECTION)
            .bool("enabled", true, "Turn the parachute on or off.")
            .bool("recipe", true, "Allow crafting the parachute (4 phantom membrane, 4 string, 1 leather).")
            .integer("uses", 5, 1, 10000, "How many times a parachute opens before it is used up.")
            .integer("auto_open_fall_blocks", 5, 1, 1000,
                    "Open by itself after falling more than this many blocks (players can turn auto-open off for themselves).")
            .bool("auto_open_default", true, "Whether auto-open starts on for players who never changed it.")
            .bool("manual_open", true,
                    "Let players open it early: jump while falling (sneak on Minecraft 1.21.1, which doesn't tell the server about mid-air jumps).")
            .decimal("fall_speed", 0.1, 0.02, 1.0,
                    "Fastest you fall (blocks per tick) under an open parachute. 0.1 is 2 blocks a second; 1.0 is about as fast as plain slow falling allows.")
            .decimal("steering_speed", 0.25, 0.0, 2.0,
                    "Sideways speed (blocks per tick) while holding forward under an open parachute. 0 turns steering off.")
            .integer("anvil_cost", 1, 1, 39, "Levels it costs to fit a parachute to a chestplate in an anvil.")
            .bool("grindstone_removal", false,
                    "Let a grindstone take the parachute off a chestplate and give the parachute item back.");

    public boolean enabled() {
        return config.bool(SECTION + ".enabled");
    }

    public boolean recipe() {
        return config.bool(SECTION + ".recipe");
    }

    public int uses() {
        return config.integer(SECTION + ".uses");
    }

    public int autoOpenFallBlocks() {
        return config.integer(SECTION + ".auto_open_fall_blocks");
    }

    public boolean autoOpenDefault() {
        return config.bool(SECTION + ".auto_open_default");
    }

    public boolean manualOpen() {
        return config.bool(SECTION + ".manual_open");
    }

    public double fallSpeed() {
        return config.decimal(SECTION + ".fall_speed");
    }

    public double steeringSpeed() {
        return config.decimal(SECTION + ".steering_speed");
    }

    public int anvilCost() {
        return config.integer(SECTION + ".anvil_cost");
    }

    public boolean grindstoneRemoval() {
        return config.bool(SECTION + ".grindstone_removal");
    }

    /** Text after the chestplate's own name. */
    public static final String NAME_SUFFIX = " with Parachute";

    public static String usesLine(int uses) {
        return "Parachute: " + uses + (uses == 1 ? " use left" : " uses left");
    }

    public static final String USES_LINE_PREFIX = "Parachute: ";
}
