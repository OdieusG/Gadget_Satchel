package io.github.odieusg.gadgetsatchel.neoforge;

import io.github.odieusg.gadgetsatchel.BuildInfo;
import io.github.odieusg.gadgetsatchel.GadgetSatchelCommands;
import io.github.odieusg.gadgetsatchel.GadgetSatchelCommon;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@Mod(GadgetSatchel.MOD_ID)
public final class NeoForgeEntrypoint {
    public NeoForgeEntrypoint(IEventBus modBus) {
        ConfigManager config = GadgetSatchelCommon.start("NeoForge", BuildInfo.MINECRAFT_VERSION, FMLPaths.CONFIGDIR.get());
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                GadgetSatchelCommands.register(event.getDispatcher(), config, GadgetSatchelCommon.LOGGER::info));
    }
}
