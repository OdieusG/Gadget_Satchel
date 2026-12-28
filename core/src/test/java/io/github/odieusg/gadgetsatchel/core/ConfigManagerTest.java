package io.github.odieusg.gadgetsatchel.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigManagerTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void writesEverySectionWithCommentsToANewFile() throws Exception {
        Path file = temporaryDirectory.resolve("config.toml");
        ConfigManager config = new ConfigManager(file);

        assertNull(config.loadOrCreate());

        String contents = Files.readString(file);
        assertTrue(contents.contains("[resource_pack]\n"));
        assertTrue(contents.contains("port = 25600"));
        long comments = contents.lines().filter(line -> line.startsWith("# ")).count();
        assertEquals(ConfigManager.keys().size() + 2, comments);
    }

    @Test
    void loadsAFileSavedWithAUtf8Bom() throws Exception {
        Path file = temporaryDirectory.resolve("config.toml");
        Files.writeString(file, "\uFEFF[resource_pack]\nport = 8080\n");
        ConfigManager config = new ConfigManager(file);

        assertNull(config.loadOrCreate());
        assertEquals(8080, config.integer("resource_pack.port"));
    }

    @Test
    void brokenFileAtStartupUsesDefaultsAndRefusesSetUntilFixed() throws Exception {
        Path file = temporaryDirectory.resolve("config.toml");
        String broken = "[resource_pack]\nport = = 7\n";
        Files.writeString(file, broken);
        ConfigManager config = new ConfigManager(file);

        assertTrue(config.loadOrCreate() != null);
        assertEquals(25600, config.integer("resource_pack.port"));
        assertThrows(ConfigException.class, () -> config.set("resource_pack.port", "50"));
        assertEquals(broken, Files.readString(file));

        Files.writeString(file, "[resource_pack]\nport = 30\n");
        config.reload();
        assertNull(config.loadError());
        assertEquals(30, config.integer("resource_pack.port"));
    }

    @Test
    void addsMissingKeysAndKeepsExistingValues() throws Exception {
        Path file = temporaryDirectory.resolve("config.toml");
        Files.writeString(file, "[resource_pack]\nrequired = true\n");
        ConfigManager config = new ConfigManager(file);

        config.loadOrCreate();

        assertTrue(config.bool("resource_pack.required"));
        assertTrue(Files.readString(file).contains("port = 25600"));
    }

    @Test
    void rejectsOutOfRangeAndWrongTypesWithoutChangingAnything() throws Exception {
        Path file = temporaryDirectory.resolve("config.toml");
        ConfigManager config = new ConfigManager(file);
        config.loadOrCreate();
        String before = Files.readString(file);

        assertThrows(ConfigException.class, () -> config.set("resource_pack.port", "70000"));
        assertThrows(ConfigException.class, () -> config.set("resource_pack.port", "abc"));
        assertThrows(ConfigException.class, () -> config.set("resource_pack.required", "yes"));
        assertThrows(ConfigException.class, () -> config.set("resource_pack.nope", "1"));

        assertEquals(before, Files.readString(file));
    }

    @Test
    void textValuesWorkWithOrWithoutQuotes() throws Exception {
        ConfigManager config = new ConfigManager(temporaryDirectory.resolve("config.toml"));
        config.loadOrCreate();

        config.set("resource_pack.public_host", "play.example.net");
        assertEquals("play.example.net", config.string("resource_pack.public_host"));
        config.set("resource_pack.prompt", "\"Hello \\\"world\\\"\"");
        assertEquals("Hello \"world\"", config.string("resource_pack.prompt"));
        assertEquals(0, config.reload());
    }

    @Test
    void wrongSectionTypeIsRejectedOnReload() throws Exception {
        Path file = temporaryDirectory.resolve("config.toml");
        ConfigManager config = new ConfigManager(file);
        config.loadOrCreate();
        config.set("resource_pack.port", "75");
        Files.writeString(file, "resource_pack = true\n");

        assertThrows(ConfigException.class, config::reload);
        assertEquals(75, config.integer("resource_pack.port"));
    }

    @Test
    void reloadCountsChangedValues() throws Exception {
        Path file = temporaryDirectory.resolve("config.toml");
        ConfigManager config = new ConfigManager(file);
        config.loadOrCreate();
        int before = config.generation();
        Files.writeString(file, "[resource_pack]\nport = 80\n");

        assertEquals(1, config.reload());
        assertTrue(config.generation() > before);
    }
}
