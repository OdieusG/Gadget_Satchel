package io.github.odieusg.gadgetsatchel.core;

/** [grappling_hook] */
public record GrapplingHookSettings(ConfigManager config) {
    public static final String SECTION = "grappling_hook";
    public static final FeatureSettings DEFINITION = builder -> builder.section(SECTION)
            .bool("enabled", true, "Turn the grappling hook on or off.")
            .bool("recipe", true, "Allow crafting the hook (3 iron ingots, tripwire hook, lead, 2 string).")
            .integer("range", 32, 4, 128, "How far (in blocks) the hook flies before it falls back.")
            .decimal("throw_speed", 2.0, 0.2, 6.0, "How fast the hook flies, in blocks per tick.")
            .decimal("pull_speed", 0.9, 0.1, 4.0, "How fast the rope pulls you to the hook, in blocks per tick.")
            .decimal("lower_speed", 0.35, 0.05, 2.0, "How fast you're let down when the hook catches below you.")
            .decimal("damage", 2.0, 0.0, 100.0, "Damage the blade does to a mob or player it hits. 0 lets you pull animals around.")
            .decimal("mob_pull_strength", 1.2, 0.0, 5.0, "How hard a hooked mob or player is pulled toward you.")
            .bool("pull_players", true, "Allow pulling other players (only where PvP is allowed).")
            .integer("cooldown_ticks", 20, 0, 1200, "Ticks before the hook can be thrown again (20 ticks = 1 second).")
            .integer("durability", 64, 1, 100000, "Throws before the hook breaks.")
            .integer("repair_per_ingot", 16, 1, 100000, "Throws an iron ingot restores in an anvil.")
            .integer("anvil_cost", 1, 1, 39, "Levels an anvil repair costs.");

    public boolean enabled() {
        return config.bool(SECTION + ".enabled");
    }

    public boolean recipe() {
        return config.bool(SECTION + ".recipe");
    }

    public int range() {
        return config.integer(SECTION + ".range");
    }

    public double throwSpeed() {
        return config.decimal(SECTION + ".throw_speed");
    }

    public double pullSpeed() {
        return config.decimal(SECTION + ".pull_speed");
    }

    public double lowerSpeed() {
        return config.decimal(SECTION + ".lower_speed");
    }

    public double damage() {
        return config.decimal(SECTION + ".damage");
    }

    public double mobPullStrength() {
        return config.decimal(SECTION + ".mob_pull_strength");
    }

    public boolean pullPlayers() {
        return config.bool(SECTION + ".pull_players");
    }

    public int cooldownTicks() {
        return config.integer(SECTION + ".cooldown_ticks");
    }

    public int durability() {
        return config.integer(SECTION + ".durability");
    }

    public int repairPerIngot() {
        return config.integer(SECTION + ".repair_per_ingot");
    }

    public int anvilCost() {
        return config.integer(SECTION + ".anvil_cost");
    }
}
