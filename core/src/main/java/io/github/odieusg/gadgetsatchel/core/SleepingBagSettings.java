package io.github.odieusg.gadgetsatchel.core;

/** [sleeping_bag] */
public record SleepingBagSettings(ConfigManager config) {
    public static final String SECTION = "sleeping_bag";
    public static final FeatureSettings DEFINITION = builder -> builder.section(SECTION)
            .bool("enabled", true, "Turn the sleeping bag on or off.")
            .bool("recipe", true, "Allow crafting sleeping bags (3 wool of one colour over 3 leather).")
            .bool("monsters_block_sleep", true, "Refuse to sleep with monsters nearby, like a bed.")
            .bool("reset_phantom_timer", true, "Sleeping in a bag counts as rest, so phantoms stay away like after a bed.");

    public boolean enabled() {
        return config.bool(SECTION + ".enabled");
    }

    public boolean recipe() {
        return config.bool(SECTION + ".recipe");
    }

    public boolean monstersBlockSleep() {
        return config.bool(SECTION + ".monsters_block_sleep");
    }

    public boolean resetPhantomTimer() {
        return config.bool(SECTION + ".reset_phantom_timer");
    }
}
