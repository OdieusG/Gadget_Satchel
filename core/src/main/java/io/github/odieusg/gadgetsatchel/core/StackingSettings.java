package io.github.odieusg.gadgetsatchel.core;

/** [stacking] How many new, unused items share a slot. */
public record StackingSettings(ConfigManager config) {
    public static final String SECTION = "stacking";
    public static final FeatureSettings DEFINITION = builder -> builder.section(SECTION)
            .integer("stack_size", 16, 1, 64,
                    "How many new, unused items stack in one slot (all items except fuel cells, which use "
                            + "jetpack.fuel_cell_stack_size). An item splits off on its own once it's used: a drained "
                            + "battery, a worn hook, a compass that has searched, or a unit holding an animal. "
                            + "Sleeping bags stack only with the same colour.");

    public int stackSize() {
        return config.integer(SECTION + ".stack_size");
    }
}
