package io.github.odieusg.gadgetsatchel.core;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Which of our recipes go in the players' recipe book. Each one is shown while its item and its
 * recipe are both turned on, and taken out again when either is turned off. The ore detector's
 * refills stay out: any firework star would fit them, which would only confuse the book.
 */
public final class RecipeBook {
    private RecipeBook() {
    }

    /** Recipe name (without the namespace) to whether it should be in the book right now. */
    public static Map<String, Boolean> entries(ConfigManager config) {
        Map<String, Boolean> entries = new LinkedHashMap<>();
        ParachuteSettings parachute = new ParachuteSettings(config);
        entries.put("parachute", parachute.enabled() && parachute.recipe());
        OreDetectorSettings detector = new OreDetectorSettings(config);
        entries.put("ore_detector", detector.enabled() && detector.recipe());
        GrapplingHookSettings hook = new GrapplingHookSettings(config);
        entries.put("grappling_hook", hook.enabled() && hook.recipe());
        SleepingBagSettings bag = new SleepingBagSettings(config);
        for (String color : GadgetKind.COLORS) {
            entries.put("sleeping_bag_" + color, bag.enabled() && bag.recipe());
        }
        JetpackSettings jetpack = new JetpackSettings(config);
        entries.put("jetpack", jetpack.enabled() && jetpack.recipe());
        entries.put("fuel_cell", jetpack.enabled() && jetpack.fuelRecipe());
        NetherCompassSettings compass = new NetherCompassSettings(config);
        entries.put("nether_compass", compass.enabled() && compass.recipe());
        FireballShieldSettings deflector = new FireballShieldSettings(config);
        entries.put("fireball_deflector", deflector.enabled() && deflector.recipe());
        PetUnitSettings pet = new PetUnitSettings(config);
        entries.put("pet_containment_unit", pet.enabled() && pet.recipe());
        CreatureCatcherSettings catcher = new CreatureCatcherSettings(config);
        entries.put("creature_catcher", catcher.enabled() && catcher.recipe());
        return entries;
    }
}
