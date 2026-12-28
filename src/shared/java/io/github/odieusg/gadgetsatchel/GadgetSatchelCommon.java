package io.github.odieusg.gadgetsatchel;

import com.mojang.logging.LogUtils;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import org.slf4j.Logger;

import java.nio.file.Path;

/** Start-up shared by Fabric, NeoForge and Forge. */
public final class GadgetSatchelCommon {
    public static final Logger LOGGER = LogUtils.getLogger();

    private GadgetSatchelCommon() {
    }

    public static ConfigManager start(String loader, String minecraftVersion, Path configDirectory) {
        LOGGER.info(GadgetSatchel.loadMessage(loader, minecraftVersion));
        ConfigManager config = new ConfigManager(configDirectory.resolve(GadgetSatchel.MOD_ID + ".toml"));
        String configError = config.loadOrCreate();
        if (configError != null) {
            LOGGER.error(GadgetSatchel.MOD_NAME + " config could not be loaded, using defaults until it is fixed and reloaded: {}", configError);
        }
        GadgetSatchelRuntime.init(config);
        return config;
    }
}
