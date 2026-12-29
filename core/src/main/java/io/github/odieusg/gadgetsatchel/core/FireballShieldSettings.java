package io.github.odieusg.gadgetsatchel.core;

/** [fireball_deflector] */
public record FireballShieldSettings(ConfigManager config) {
    public static final String SECTION = "fireball_deflector";
    public static final FeatureSettings DEFINITION = builder -> builder.section(SECTION)
            .bool("enabled", true, "Turn the fireball deflector (the shield upgrade) on or off.")
            .bool("recipe", true, "Allow crafting the deflector plate (8 magma cream around a blaze rod).")
            .decimal("reflected_damage", 6.0, 0.0, 100.0,
                    "Damage a sent-back fireball does to the mob it hits. Blazes don't burn, so this is plain damage. "
                            + "A blaze has 20 health.")
            .integer("shield_damage_per_deflect", 1, 0, 1000, "Durability a shield loses for each fireball it sends back.")
            .integer("anvil_cost", 1, 1, 39, "Levels it costs to fit the deflector to a shield in an anvil.");

    public boolean enabled() {
        return config.bool(SECTION + ".enabled");
    }

    public boolean recipe() {
        return config.bool(SECTION + ".recipe");
    }

    public double reflectedDamage() {
        return config.decimal(SECTION + ".reflected_damage");
    }

    public int shieldDamagePerDeflect() {
        return config.integer(SECTION + ".shield_damage_per_deflect");
    }

    public int anvilCost() {
        return config.integer(SECTION + ".anvil_cost");
    }

    public static final String NAME_SUFFIX = " with Fireball Deflector";
    public static final String LINE_PREFIX = "Fireball Deflector";
    public static final String LINE = LINE_PREFIX + ": blocking sends small fireballs back at whoever threw them";
}
