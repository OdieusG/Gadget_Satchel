package io.github.odieusg.gadgetsatchel.core;

/** [nether_compass] */
public record NetherCompassSettings(ConfigManager config) {
    public static final String SECTION = "nether_compass";
    /** Bastions and fortresses are placed one per 27 x 27 chunk region (432 blocks); searches go region by region. */
    public static final int REGION_BLOCKS = 432;
    public static final FeatureSettings DEFINITION = builder -> builder.section(SECTION)
            .bool("enabled", true, "Turn the Nether compass on or off.")
            .bool("recipe", true,
                    "Allow crafting the Nether compass (a compass, an ender pearl, 4 nether quartz and 3 blaze powder).")
            .integer("search_radius", 6000, 500, 30000,
                    "How far (in blocks) a search looks for an undiscovered bastion or fortress. Bigger searches take longer.")
            .integer("blaze_powder_per_search", 1, 0, 64,
                    "Blaze powder each search uses (only taken when something is found). 0 makes searches free.")
            .integer("cooldown_ticks", 20, 0, 1200, "Ticks between searches (20 ticks = 1 second).");

    public boolean enabled() {
        return config.bool(SECTION + ".enabled");
    }

    public boolean recipe() {
        return config.bool(SECTION + ".recipe");
    }

    public int searchRadius() {
        return config.integer(SECTION + ".search_radius");
    }

    /** The search radius in placement regions, as the game's structure search counts it. */
    public int searchRegions() {
        return Math.max(1, (searchRadius() + REGION_BLOCKS - 1) / REGION_BLOCKS);
    }

    public int blazePowderPerSearch() {
        return config.integer(SECTION + ".blaze_powder_per_search");
    }

    public int cooldownTicks() {
        return config.integer(SECTION + ".cooldown_ticks");
    }

    /** What the compass looks for after {@code current} ("bastion" first). */
    public static String next(String current) {
        return "bastion".equals(current) ? "fortress" : "bastion";
    }

    public static String structureId(String target) {
        return "bastion".equals(target) ? "minecraft:bastion_remnant" : "minecraft:fortress";
    }

    public static String label(String target) {
        return "bastion".equals(target) ? "bastion" : "fortress";
    }

    public static final String HINT_PREFIX = "Right-click";
    public static final String TARGET_PREFIX = "Pointing to";

    public static String hint(String current, int powder) {
        return HINT_PREFIX + " in the Nether to find the nearest undiscovered " + label(next(current))
                + (powder > 0 ? " (" + powder + " blaze powder)" : "");
    }
}
