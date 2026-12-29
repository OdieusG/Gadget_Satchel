package io.github.odieusg.gadgetsatchel;

import io.github.odieusg.gadgetsatchel.bag.SleepingBag;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.detector.OreDetector;
import io.github.odieusg.gadgetsatchel.hook.GrapplingHook;
import io.github.odieusg.gadgetsatchel.item.Chestplates;
import io.github.odieusg.gadgetsatchel.item.Recipes;
import io.github.odieusg.gadgetsatchel.jetpack.Jetpack;
import io.github.odieusg.gadgetsatchel.compass.NetherCompass;
import io.github.odieusg.gadgetsatchel.pack.PackSender;
import io.github.odieusg.gadgetsatchel.parachute.Parachute;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Everything that runs on the server tick. Each item adds its own tick here. */
public final class GadgetSatchelRuntime {
    private static ConfigManager config;
    private static final Set<UUID> online = new HashSet<>();
    private static long ticks;
    /** Config generation the players' recipe books were last brought up to date with. */
    private static int bookGeneration = -1;

    private GadgetSatchelRuntime() {
    }

    public static void init(ConfigManager loadedConfig) {
        config = loadedConfig;
        Features.register();
    }

    public static ConfigManager config() {
        return config;
    }

    public static long ticks() {
        return ticks;
    }

    public static void tick(MinecraftServer server) {
        if (config == null) {
            return;
        }
        ticks++;
        if (ticks % 20 == 1) {
            PackSender.ensureServer(config);
        }
        int generation = config.generation();
        boolean settingsChanged = generation != bookGeneration;
        bookGeneration = generation;
        Set<UUID> now = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            now.add(id);
            if (!online.contains(id)) {
                PackSender.send(player, config);
            }
            if (!online.contains(id) || settingsChanged) {
                Recipes.updateBook(player, config);
            }
            Chestplates.returnGadgets(player);
            Jetpack.tick(player, config);
            Parachute.tick(player, config);
            OreDetector.tick(player, config, ticks);
            GrapplingHook.tick(player, config);
            SleepingBag.tick(player);
        }
        for (UUID gone : online) {
            if (!now.contains(gone)) {
                Parachute.forget(gone);
                Jetpack.forget(gone);
                NetherCompass.forget(gone);
                OreDetector.forget(gone, config);
                GrapplingHook.forget(gone);
                SleepingBag.forget(gone);
            }
        }
        online.clear();
        online.addAll(now);
        if (ticks % 100 == 50) {
            for (ServerLevel level : server.getAllLevels()) {
                GrapplingHook.sweep(level);
            }
        }
    }

    public static void stop() {
        GrapplingHook.stopAll();
        PackSender.stopServer();
        online.clear();
    }
}
