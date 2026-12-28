package io.github.odieusg.gadgetsatchel.fabric;

import io.github.odieusg.gadgetsatchel.BuildInfo;
import io.github.odieusg.gadgetsatchel.GadgetSatchelCommands;
import io.github.odieusg.gadgetsatchel.GadgetSatchelCommon;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricEntrypoint implements ModInitializer {
    @Override
    public void onInitialize() {
        ConfigManager config = GadgetSatchelCommon.start("Fabric", BuildInfo.MINECRAFT_VERSION,
                FabricLoader.getInstance().getConfigDir());
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                GadgetSatchelCommands.register(dispatcher, config, GadgetSatchelCommon.LOGGER::info));
    }
}
