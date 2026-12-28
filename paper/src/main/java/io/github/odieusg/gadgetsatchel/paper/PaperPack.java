package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import io.github.odieusg.gadgetsatchel.core.PackFile;
import io.github.odieusg.gadgetsatchel.core.PackServer;
import io.github.odieusg.gadgetsatchel.core.ResourcePackSettings;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.UUID;

/** Hands the item pack to players as they join. */
final class PaperPack implements Listener {
    static final UUID PACK_ID = UUID.nameUUIDFromBytes((GadgetSatchel.MOD_ID + ":pack").getBytes(StandardCharsets.UTF_8));

    private final Plugin plugin;
    private final ConfigManager config;
    private final PackServer server = new PackServer();
    private String lastError;

    PaperPack(Plugin plugin, ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
    }

    void ensureServer() {
        ResourcePackSettings settings = new ResourcePackSettings(config);
        int port = settings.enabled() && settings.url().isEmpty() ? settings.port() : 0;
        String error = server.ensure(port, PackFile.get(), plugin.getLogger()::info);
        if (error != null && !error.equals(lastError)) {
            plugin.getLogger().severe(error);
        }
        lastError = error;
    }

    void stopServer() {
        server.stop();
    }

    String status() {
        ResourcePackSettings settings = new ResourcePackSettings(config);
        PackFile pack = PackFile.get();
        if (pack == null) {
            return "This jar has no resource pack.";
        }
        String where = !settings.url().isEmpty() ? "your own link: " + settings.url()
                : server.running() ? "built-in server on port " + settings.port()
                : "nowhere (the built-in server isn't running" + (lastError == null ? "" : ": " + lastError) + ")";
        return "Pack " + pack.fileName() + " (SHA-1 " + pack.sha1() + ") is handed out from " + where
                + (settings.enabled() ? "." : ". Sending is turned off (resource_pack.enabled).");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        send(event.getPlayer());
    }

    void send(Player player) {
        ResourcePackSettings settings = new ResourcePackSettings(config);
        PackFile pack = PackFile.get();
        if (!settings.enabled() || pack == null) {
            return;
        }
        InetSocketAddress virtualHost = player.getVirtualHost();
        String url = settings.downloadUrl(virtualHost == null ? null : virtualHost.getHostString(), pack.fileName());
        if (url == null) {
            return;
        }
        String hash = settings.url().isEmpty() || settings.sha1().isEmpty() ? pack.sha1() : settings.sha1();
        Component prompt = settings.prompt().isBlank() ? null : Component.text(settings.prompt());
        player.setResourcePack(PACK_ID, url, HexFormat.of().parseHex(hash), prompt, settings.required());
    }
}
