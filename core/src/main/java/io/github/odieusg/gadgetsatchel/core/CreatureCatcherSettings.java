package io.github.odieusg.gadgetsatchel.core;

import java.util.List;

/** [creature_catcher] */
public record CreatureCatcherSettings(ConfigManager config) {
    public static final String SECTION = "creature_catcher";
    public static final List<String> DEFAULT_EXCLUDED = List.of(
            "minecraft:wither", "minecraft:ender_dragon", "minecraft:warden", "minecraft:elder_guardian");
    public static final FeatureSettings DEFINITION = builder -> builder.section(SECTION)
            .bool("enabled", true, "Turn the creature catcher on or off.")
            .bool("recipe", true, "Allow crafting the catcher (an eye of ender, 4 glass and 4 gold ingots).")
            .list("excluded", DEFAULT_EXCLUDED, "[a-z0-9_.-]+:[a-z0-9/._-]+", "\"minecraft:warden\"",
                    "Mobs the catcher never takes (entity ids). Bosses by default.")
            .list("allowed", List.of(), "[a-z0-9_.-]+:[a-z0-9/._-]+", "\"minecraft:villager\"",
                    "If not empty, the catcher only takes these mobs (entity ids). Empty takes any mob not excluded.");

    public boolean enabled() {
        return config.bool(SECTION + ".enabled");
    }

    public boolean recipe() {
        return config.bool(SECTION + ".recipe");
    }

    /** Whether the catcher may take a mob of this entity id. */
    public boolean canCatch(String entityId) {
        if (config.list(SECTION + ".excluded").contains(entityId)) {
            return false;
        }
        List<String> allowed = config.list(SECTION + ".allowed");
        return allowed.isEmpty() || allowed.contains(entityId);
    }

    public static final String HOLDS_PREFIX = "Holds: ";
    public static final String EMPTY_LINE = "Empty: right-click a villager or a mob to catch it";
}
