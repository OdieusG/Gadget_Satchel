package io.github.odieusg.gadgetsatchel.forge;

import io.github.odieusg.gadgetsatchel.GadgetSatchelCommands;
import io.github.odieusg.gadgetsatchel.GadgetSatchelCommon;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;

/** Forge entrypoint for Forge's newer event bus (Minecraft 1.21.6 and later). */
@Mod(GadgetSatchel.MOD_ID)
public final class ForgeEntrypoint {
    public ForgeEntrypoint() {
        ConfigManager config = ForgeCommon.init();
        RegisterCommandsEvent.BUS.addListener(event ->
                GadgetSatchelCommands.register(event.getDispatcher(), config, GadgetSatchelCommon.LOGGER::info));
    }
}
