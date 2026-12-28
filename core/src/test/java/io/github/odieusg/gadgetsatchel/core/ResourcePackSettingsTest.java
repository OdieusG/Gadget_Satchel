package io.github.odieusg.gadgetsatchel.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ResourcePackSettingsTest {
    @TempDir
    Path temporaryDirectory;

    private ResourcePackSettings settings() {
        ConfigManager config = new ConfigManager(temporaryDirectory.resolve("config.toml"));
        config.loadOrCreate();
        return new ResourcePackSettings(config);
    }

    @Test
    void usesTheAddressThePlayerTyped() {
        ResourcePackSettings settings = settings();
        assertEquals("http://mc.example.org:25600/p.zip", settings.downloadUrl("mc.example.org", "p.zip"));
        assertEquals("http://mc.example.org:25600/p.zip", settings.downloadUrl("mc.example.org.", "p.zip"));
        assertEquals("http://mc.example.org:25600/p.zip", settings.downloadUrl("mc.example.org\0FML3\0", "p.zip"));
        assertEquals("http://localhost:25600/p.zip", settings.downloadUrl(null, "p.zip"));
        assertEquals("http://[::1]:25600/p.zip", settings.downloadUrl("::1", "p.zip"));
    }

    @Test
    void publicHostAndOwnUrlWin() throws Exception {
        ResourcePackSettings settings = settings();
        settings.config().set("resource_pack.public_host", "1.2.3.4");
        assertEquals("http://1.2.3.4:25600/p.zip", settings.downloadUrl("mc.example.org", "p.zip"));
        settings.config().set("resource_pack.url", "https://cdn.example.org/pack.zip");
        assertEquals("https://cdn.example.org/pack.zip", settings.downloadUrl("mc.example.org", "p.zip"));
    }

    @Test
    void portZeroWithoutUrlMeansNoLink() throws Exception {
        ResourcePackSettings settings = settings();
        settings.config().set("resource_pack.port", "0");
        assertNull(settings.downloadUrl("mc.example.org", "p.zip"));
    }
}
