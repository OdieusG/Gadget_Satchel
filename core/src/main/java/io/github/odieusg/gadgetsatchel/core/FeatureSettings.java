package io.github.odieusg.gadgetsatchel.core;

import java.util.List;

/** One config section. Each item adds its own section here, so new items don't touch the others. */
public interface FeatureSettings {
    List<FeatureSettings> ALL = List.of(
            ResourcePackSettings.DEFINITION,
            StackingSettings.DEFINITION,
            ParachuteSettings.DEFINITION,
            OreDetectorSettings.DEFINITION,
            GrapplingHookSettings.DEFINITION,
            SleepingBagSettings.DEFINITION,
            JetpackSettings.DEFINITION,
            NetherCompassSettings.DEFINITION,
            FireballShieldSettings.DEFINITION,
            PetUnitSettings.DEFINITION,
            CreatureCatcherSettings.DEFINITION
    );

    void define(ConfigManager.Builder builder);
}
