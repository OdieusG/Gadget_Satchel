package io.github.odieusg.gadgetsatchel.core;

/** [jetpack] */
public record JetpackSettings(ConfigManager config) {
    public static final String SECTION = "jetpack";
    public static final FeatureSettings DEFINITION = builder -> builder.section(SECTION)
            .bool("enabled", true, "Turn the jetpack on or off.")
            .bool("recipe", true,
                    "Allow crafting the jetpack (4 iron ingots, a redstone block, a hopper and 2 blaze rods).")
            .bool("fuel_recipe", true,
                    "Allow crafting fuel cells (a ghast tear and 4 blaze powder in a glass bottle).")
            .integer("seconds_per_cell", 30, 1, 3600, "Seconds of flight one fuel cell gives.")
            .integer("fuel_cell_stack_size", 16, 1, 64, "How many fuel cells stack in one slot.")
            .decimal("climb_speed", 0.5, 0.05, 3.0,
                    "Fastest you climb (blocks per tick) while holding jump. 0.5 is 10 blocks a second.")
            .decimal("acceleration", 0.12, 0.01, 1.0,
                    "How quickly the jetpack speeds you up, in blocks per tick each tick. Gravity is 0.08.")
            .decimal("flying_speed", 0.5, 0.0, 3.0,
                    "Sideways speed (blocks per tick) while holding a movement key in the air. 0 turns steering off. "
                            + "Minecraft 1.21.1 doesn't tell the server about movement keys, so there you steer like a normal jump.")
            .integer("start_delay_ticks", 5, 0, 100,
                    "Ticks jump has to be held in the air before the jetpack fires, so a normal jump doesn't burn fuel.")
            .bool("parachute_on_empty", true,
                    "Open the chestplate's parachute (if it has one) when the fuel runs out in mid-air.")
            .integer("anvil_cost", 1, 1, 39, "Levels it costs to fit a jetpack to a chestplate in an anvil.")
            .bool("grindstone_removal", false,
                    "Let a grindstone take the jetpack off a chestplate and give the jetpack item back.");

    public boolean enabled() {
        return config.bool(SECTION + ".enabled");
    }

    public boolean recipe() {
        return config.bool(SECTION + ".recipe");
    }

    public boolean fuelRecipe() {
        return config.bool(SECTION + ".fuel_recipe");
    }

    public int secondsPerCell() {
        return config.integer(SECTION + ".seconds_per_cell");
    }

    public int ticksPerCell() {
        return secondsPerCell() * 20;
    }

    public int fuelCellStackSize() {
        return config.integer(SECTION + ".fuel_cell_stack_size");
    }

    public double climbSpeed() {
        return config.decimal(SECTION + ".climb_speed");
    }

    public double acceleration() {
        return config.decimal(SECTION + ".acceleration");
    }

    public double flyingSpeed() {
        return config.decimal(SECTION + ".flying_speed");
    }

    public int startDelayTicks() {
        return config.integer(SECTION + ".start_delay_ticks");
    }

    public boolean parachuteOnEmpty() {
        return config.bool(SECTION + ".parachute_on_empty");
    }

    public int anvilCost() {
        return config.integer(SECTION + ".anvil_cost");
    }

    public boolean grindstoneRemoval() {
        return config.bool(SECTION + ".grindstone_removal");
    }

    public static final String FUEL_LINE_PREFIX = "Jetpack: ";

    /** The tooltip line for a chestplate's jetpack with {@code ticks} of fuel left in its cell. */
    public static String fuelLine(int ticks) {
        if (ticks <= 0) {
            return FUEL_LINE_PREFIX + "no cell loaded (fuel cells in your inventory are used as needed)";
        }
        int seconds = (ticks + 19) / 20;
        return FUEL_LINE_PREFIX + seconds + (seconds == 1 ? " second" : " seconds") + " of fuel loaded";
    }
}
