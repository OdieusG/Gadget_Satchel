package io.github.odieusg.gadgetsatchel.core;

/** [pet_containment_unit] */
public record PetUnitSettings(ConfigManager config) {
    public static final String SECTION = "pet_containment_unit";
    public static final FeatureSettings DEFINITION = builder -> builder.section(SECTION)
            .bool("enabled", true, "Turn the pet containment unit on or off.")
            .bool("recipe", true, "Allow crafting the unit (an ender pearl, 4 glass and 4 iron ingots).")
            .bool("owner_only", true, "Only the pet's owner can let it out (anyone holding the unit can when off).");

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
    public static final String EMPTY_LINE = "Empty: right-click your tamed pet to put it in";
}
