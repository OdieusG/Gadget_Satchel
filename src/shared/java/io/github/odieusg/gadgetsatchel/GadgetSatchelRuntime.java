package io.github.odieusg.gadgetsatchel;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.pack.PackSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Everything that runs on the server tick. Each item adds its own tick here. */
public final class GadgetSatchelRuntime {
    private static ConfigManager config;
    private static final Set<UUID> online = new HashSet<>();
    private static long ticks;

    private GadgetSatchelRuntime() {
    }

    public static void init(ConfigManager loadedConfig) {
        config = loadedConfig;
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
        Set<UUID> now = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            now.add(id);
            if (!online.contains(id)) {
                PackSender.send(player, config);
            }
        }
        online.clear();
        online.addAll(now);
    }

    public static void stop() {
        PackSender.stopServer();
        online.clear();
    }
}
