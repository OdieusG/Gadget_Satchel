package io.github.odieusg.gadgetsatchel.pack;

import io.github.odieusg.gadgetsatchel.GadgetSatchelCommon;
import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import io.github.odieusg.gadgetsatchel.core.PackFile;
import io.github.odieusg.gadgetsatchel.core.PackServer;
import io.github.odieusg.gadgetsatchel.core.ResourcePackSettings;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.net.SocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Hands the item pack to players as they join. */
public final class PackSender {
    public static final UUID PACK_ID = UUID.nameUUIDFromBytes((GadgetSatchel.MOD_ID + ":pack").getBytes(StandardCharsets.UTF_8));
    private static final PackServer SERVER = new PackServer();
    /** The address each player typed to join, keyed by their connection's remote address. */
    private static final Map<SocketAddress, String> HOSTS = new ConcurrentHashMap<>();
    private static String lastError;

    private PackSender() {
    }

    public static void rememberHost(SocketAddress remote, String host) {
        if (remote != null && host != null) {
            if (HOSTS.size() > 1000) {
                HOSTS.clear();
            }
            HOSTS.put(remote, host);
        }
    }

    public static void ensureServer(ConfigManager config) {
        ResourcePackSettings settings = new ResourcePackSettings(config);
        int port = settings.enabled() && settings.url().isEmpty() ? settings.port() : 0;
        String error = SERVER.ensure(port, PackFile.get(), GadgetSatchelCommon.LOGGER::info);
        if (error != null && !error.equals(lastError)) {
            GadgetSatchelCommon.LOGGER.error(error);
        }
        lastError = error;
    }

    public static void stopServer() {
        SERVER.stop();
    }

    public static String status(ConfigManager config) {
        ResourcePackSettings settings = new ResourcePackSettings(config);
        PackFile pack = PackFile.get();
        if (pack == null) {
            return "This jar has no resource pack.";
        }
        String where = !settings.url().isEmpty() ? "your own link: " + settings.url()
                : SERVER.running() ? "built-in server on port " + settings.port()
                : "nowhere (the built-in server isn't running" + (lastError == null ? "" : ": " + lastError) + ")";
        return "Pack " + pack.fileName() + " (SHA-1 " + pack.sha1() + ") is handed out from " + where
                + (settings.enabled() ? "." : ". Sending is turned off (resource_pack.enabled).");
    }

    public static void send(ServerPlayer player, ConfigManager config) {
        ResourcePackSettings settings = new ResourcePackSettings(config);
        PackFile pack = PackFile.get();
        if (!settings.enabled() || pack == null) {
            return;
        }
        SocketAddress remote = player.connection.getRemoteAddress();
        String url = settings.downloadUrl(remote == null ? null : HOSTS.remove(remote), pack.fileName());
        if (url == null) {
            return;
        }
        String hash = settings.url().isEmpty() || settings.sha1().isEmpty() ? pack.sha1() : settings.sha1();
        Optional<Component> prompt = settings.prompt().isBlank() ? Optional.empty()
                : Optional.of(Component.literal(settings.prompt()));
        Compat.sendResourcePack(player, PACK_ID, url, hash, settings.required(), prompt);
    }
}
