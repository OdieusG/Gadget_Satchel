package io.github.odieusg.gadgetsatchel.forge;

import io.github.odieusg.gadgetsatchel.BuildInfo;
import io.github.odieusg.gadgetsatchel.GadgetSatchelCommon;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import net.minecraftforge.fml.loading.FMLPaths;

/** Start-up shared by every Forge version; the per-version entrypoint adds the event listeners. */
final class ForgeCommon {
    private ForgeCommon() {
    }

    static ConfigManager init() {
        return GadgetSatchelCommon.start("Forge", BuildInfo.MINECRAFT_VERSION, FMLPaths.CONFIGDIR.get());
    }
}
