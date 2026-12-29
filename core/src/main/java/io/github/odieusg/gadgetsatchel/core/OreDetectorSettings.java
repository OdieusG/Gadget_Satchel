package io.github.odieusg.gadgetsatchel.core;

import java.util.List;

/** [ore_detector] */
public record OreDetectorSettings(ConfigManager config) {
    public static final String SECTION = "ore_detector";
    /** Most valuable first. Each entry is "block id=#RRGGBB". */
    public static final List<String> DEFAULT_ORES = List.of(
            "minecraft:ancient_debris=#A0522D",
            "minecraft:diamond_ore=#4AEDD9",
            "minecraft:deepslate_diamond_ore=#4AEDD9",
            "minecraft:emerald_ore=#17DD62",
            "minecraft:deepslate_emerald_ore=#17DD62",
            "minecraft:gold_ore=#FCEE4B",
            "minecraft:deepslate_gold_ore=#FCEE4B",
            "minecraft:nether_gold_ore=#FCEE4B",
            "minecraft:lapis_ore=#345EC3",
            "minecraft:deepslate_lapis_ore=#345EC3",
            "minecraft:redstone_ore=#FF1A1A",
            "minecraft:deepslate_redstone_ore=#FF1A1A",
            "minecraft:iron_ore=#D8AF93",
            "minecraft:deepslate_iron_ore=#D8AF93",
            "minecraft:copper_ore=#E77C56",
            "minecraft:deepslate_copper_ore=#E77C56",
            "minecraft:nether_quartz_ore=#F2EEE6",
            "minecraft:coal_ore=#6E6E6E",
            "minecraft:deepslate_coal_ore=#6E6E6E"
    );

    public static final FeatureSettings DEFINITION = builder -> builder.section(SECTION)
            .bool("enabled", true, "Turn the ore detector on or off.")
            .bool("recipe", true,
                    "Allow crafting the detector: redstone torch on top, iron-compass-iron in the middle, iron-redstone-iron at the bottom. On Fabric, NeoForge and Forge a data pack recipe named gadgetsatchel:ore_detector replaces it.")
            .integer("range", 24, 1, 128, "How far ahead (in blocks) the 3 by 3 beam looks.")
            .integer("battery_seconds", 600, 10, 86400, "Seconds of holding a full detector before the battery is empty.")
            .integer("redstone_charge_percent", 25, 1, 100,
                    "Battery each piece of redstone dust adds when crafted with the detector (a redstone block fills it).")
            .integer("scan_interval_ticks", 4, 1, 100, "Ticks between scans while held (20 ticks = 1 second).")
            .string("off_color", "#202020", "Light colour when no ore is in the beam or the battery is empty.")
            .list("ores", DEFAULT_ORES, "[a-z0-9_.-]+:[a-z0-9/._-]+=#[0-9A-Fa-f]{6}",
                    "\"minecraft:diamond_ore=#4AEDD9\"",
                    "Ores the beam looks for, most valuable first, each as \"block id=#RRGGBB\" (the light's colour).");

    public boolean enabled() {
        return config.bool(SECTION + ".enabled");
    }

    public boolean recipe() {
        return config.bool(SECTION + ".recipe");
    }

    public int range() {
        return config.integer(SECTION + ".range");
    }

    public int batterySeconds() {
        return config.integer(SECTION + ".battery_seconds");
    }

    public int redstoneChargePercent() {
        return config.integer(SECTION + ".redstone_charge_percent");
    }

    public int scanInterval() {
        return config.integer(SECTION + ".scan_interval_ticks");
    }

    public int offColor() {
        return OreList.parseColor(config.string(SECTION + ".off_color"), 0x202020);
    }

    public OreList ores() {
        return OreList.parse(config.list(SECTION + ".ores"));
    }
}
