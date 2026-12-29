package io.github.odieusg.gadgetsatchel.core;

/** [pet_containment_unit] */
public record PetUnitSettings(ConfigManager config) {
    public static final String SECTION = "pet_containment_unit";
    public static final java.util.List<String> DEFAULT_LIVESTOCK = java.util.List.of(
            "minecraft:cow", "minecraft:mooshroom", "minecraft:sheep", "minecraft:pig", "minecraft:chicken",
            "minecraft:goat", "minecraft:rabbit", "minecraft:bee", "minecraft:turtle", "minecraft:frog",
            "minecraft:armadillo", "minecraft:sniffer", "minecraft:strider", "minecraft:panda", "minecraft:fox",
            "minecraft:ocelot", "minecraft:polar_bear", "minecraft:horse", "minecraft:donkey", "minecraft:mule",
            "minecraft:llama", "minecraft:trader_llama", "minecraft:camel");
    public static final FeatureSettings DEFINITION = builder -> builder.section(SECTION)
            .bool("enabled", true, "Turn the pet containment unit on or off.")
            .bool("recipe", true, "Allow crafting the unit (an ender pearl, 4 glass and 4 iron ingots).")
            .bool("owner_only", true, "Only a tamed pet's owner can let it out (anyone holding the unit can when off). "
                    + "Farm animals can be let out by anyone.")
            .list("livestock", DEFAULT_LIVESTOCK, "[a-z0-9_.-]+:[a-z0-9/._-]+", "\"minecraft:cow\"",
                    "Untamed animals the unit also holds (entity ids). Anyone can catch them and anyone can let them out.");


    public boolean isLivestock(String entityId) {
        return config.list(SECTION + ".livestock").contains(entityId);
    }

    public boolean enabled() {
        return config.bool(SECTION + ".enabled");
    }

    public boolean recipe() {
        return config.bool(SECTION + ".recipe");
    }

    public boolean ownerOnly() {
        return config.bool(SECTION + ".owner_only");
    }

    public static final String HOLDS_PREFIX = "Holds: ";
    public static final String EMPTY_LINE = "Empty: right-click your tamed pet or a farm animal to put it in";
}
