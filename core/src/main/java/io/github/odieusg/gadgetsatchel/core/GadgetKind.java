package io.github.odieusg.gadgetsatchel.core;

import java.util.List;
import java.util.Locale;

/**
 * Every item in the satchel. Each is a vanilla item carrying our custom data and a
 * custom_model_data number that the resource pack turns into the item's own look.
 * The numbers must match tools/make_pack.py.
 */
public enum GadgetKind {
    PARACHUTE("parachute", "minecraft:paper", 1, "Parachute", false),
    ORE_DETECTOR("ore_detector", "minecraft:firework_star", 2, "Ore Detector", false),
    GRAPPLING_HOOK("grappling_hook", "minecraft:carrot_on_a_stick", 3, "Grappling Hook", false),
    SLEEPING_BAG("sleeping_bag", "minecraft:paper", 10, "Sleeping Bag", true),
    JETPACK("jetpack", "minecraft:paper", 5, "Jetpack", false),
    FUEL_CELL("fuel_cell", "minecraft:paper", 6, "Jetpack Fuel Cell", false),
    NETHER_COMPASS("nether_compass", "minecraft:compass", 7, "Nether Compass", false),
    FIREBALL_DEFLECTOR("fireball_deflector", "minecraft:paper", 8, "Fireball Deflector", false),
    PET_UNIT("pet_containment_unit", "minecraft:paper", 9, "Pet Containment Unit", false),
    CREATURE_CATCHER("creature_catcher", "minecraft:paper", 47, "Creature Catcher", false);

    public static final int MODEL_BASE = 4810000;
    /** The thrown hook's blade, shown while it flies. */
    public static final int HOOK_BLADE_MODEL = MODEL_BASE + 4;
    /** A pet containment unit with a pet inside. */
    public static final int PET_UNIT_FULL_MODEL = MODEL_BASE + 46;
    /** A creature catcher with a creature inside. */
    public static final int CATCHER_FULL_MODEL = MODEL_BASE + 48;
    /** Laid-out sleeping bags: MODEL_BASE + 30 + colour index. */
    public static final int PLACED_BAG_MODEL = MODEL_BASE + 30;
    /** The 16 dye colours in Minecraft's order. */
    public static final List<String> COLORS = List.of("white", "orange", "magenta", "light_blue", "yellow",
            "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

    private final String id;
    private final String baseItem;
    private final int modelOffset;
    private final String displayName;
    private final boolean colored;

    GadgetKind(String id, String baseItem, int modelOffset, String displayName, boolean colored) {
        this.id = id;
        this.baseItem = baseItem;
        this.modelOffset = modelOffset;
        this.displayName = displayName;
        this.colored = colored;
    }

    public String id() {
        return id;
    }

    public String baseItem() {
        return baseItem;
    }

    public String displayName() {
        return displayName;
    }

    public boolean colored() {
        return colored;
    }

    /** The custom_model_data number for this item; {@code color} is only used by colored items. */
    public int model(int color) {
        return MODEL_BASE + modelOffset + (colored ? Math.max(0, Math.min(15, color)) : 0);
    }

    public static GadgetKind byId(String id) {
        if (id == null) {
            return null;
        }
        for (GadgetKind kind : values()) {
            if (kind.id.equals(id)) {
                return kind;
            }
        }
        return null;
    }

    public static int colorIndex(String color) {
        return COLORS.indexOf(color.toLowerCase(Locale.ROOT));
    }

    /** "light_blue" -> "Light Blue". */
    public static String colorName(int color) {
        String name = COLORS.get(Math.max(0, Math.min(15, color)));
        StringBuilder out = new StringBuilder();
        for (String part : name.split("_")) {
            out.append(out.length() == 0 ? "" : " ").append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }
}
