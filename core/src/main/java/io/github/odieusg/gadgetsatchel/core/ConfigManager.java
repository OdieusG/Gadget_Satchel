package io.github.odieusg.gadgetsatchel.core;

import org.tomlj.Toml;
import org.tomlj.TomlArray;
import org.tomlj.TomlParseResult;
import org.tomlj.TomlTable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The TOML config. Every setting lives in a section named after its feature, for example
 * {@code parachute.uses}. Each item is its own section, so a new item only adds a section.
 */
public final class ConfigManager {
    private static final Map<String, Setting> SETTINGS = createSettings();
    private static final List<String> SECTIONS = SETTINGS.values().stream()
            .map(Setting::section).distinct().toList();

    private final Path file;
    private Map<String, Object> values = defaults();
    private String loadError;
    private int generation;

    public ConfigManager(Path file) {
        this.file = Objects.requireNonNull(file, "file");
    }

    /**
     * Loads the config file, or writes it with defaults if it doesn't exist.
     * Never throws: if the file can't be read or parsed, the defaults are used,
     * the file is left untouched, and the error message is returned (and kept
     * until a successful reload) so the caller can log it.
     *
     * @return null when the config loaded cleanly, otherwise the error message
     */
    public synchronized String loadOrCreate() {
        values = defaults();
        loadError = null;
        generation++;
        try {
            if (!Files.exists(file)) {
                write(values);
                return null;
            }
            ParsedConfig parsed = parse(readText());
            if (parsed.missingKeys()) {
                write(parsed.values());
            }
            values = parsed.values();
            return null;
        } catch (ConfigException | IOException exception) {
            values = defaults();
            loadError = exception.getMessage() + " (" + file.toAbsolutePath() + ")";
            return loadError;
        }
    }

    /** The error from the last failed load, or null when the config is fine. */
    public synchronized String loadError() {
        return loadError;
    }

    /** Goes up by one every time a value changes, so callers can cache parsed values. */
    public synchronized int generation() {
        return generation;
    }

    public synchronized Object set(String key, String rawValue) throws IOException, ConfigException {
        Setting setting = SETTINGS.get(key);
        if (setting == null) {
            throw new ConfigException("Unknown config key: " + key);
        }
        if (loadError != null) {
            throw new ConfigException("The config file has errors: " + loadError
                    + ". Fix it and run reload before changing values.");
        }
        Object newValue = parseCommandValue(setting, rawValue);
        Map<String, Object> updated = new LinkedHashMap<>(values);
        updated.put(key, newValue);
        write(updated);
        values = Collections.unmodifiableMap(updated);
        generation++;
        return newValue;
    }

    public synchronized int reload() throws IOException, ConfigException {
        ParsedConfig parsed = parse(readText());
        int changed = 0;
        for (String key : SETTINGS.keySet()) {
            if (!Objects.equals(values.get(key), parsed.values().get(key))) {
                changed++;
            }
        }
        if (parsed.missingKeys()) {
            write(parsed.values());
        }
        values = parsed.values();
        loadError = null;
        generation++;
        return changed;
    }

    public synchronized Object get(String key) {
        if (!SETTINGS.containsKey(key)) {
            throw new IllegalArgumentException("Unknown config key: " + key);
        }
        return values.get(key);
    }

    public boolean bool(String key) {
        return (Boolean) get(key);
    }

    public int integer(String key) {
        return (int) Math.min(Integer.MAX_VALUE, (Long) get(key));
    }

    public double decimal(String key) {
        return ((Number) get(key)).doubleValue();
    }

    public String string(String key) {
        return (String) get(key);
    }

    @SuppressWarnings("unchecked")
    public List<String> list(String key) {
        return (List<String>) get(key);
    }

    public static List<String> keys() {
        return List.copyOf(SETTINGS.keySet());
    }

    /** What the value looks like, for command help: for example "true or false". */
    public static String describe(String key) {
        Setting setting = SETTINGS.get(key);
        return setting == null ? "" : setting.comment();
    }

    public static String displayValue(Object value) {
        if (value instanceof List<?> list) {
            return formatArray(list);
        }
        return String.valueOf(value);
    }

    private String readText() throws IOException {
        String text = Files.readString(file, StandardCharsets.UTF_8);
        // Some Windows editors save "UTF-8 with BOM"; the BOM is not valid TOML.
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        return text;
    }

    private ParsedConfig parse(String content) throws ConfigException {
        TomlParseResult parsed = Toml.parse(content);
        if (!parsed.errors().isEmpty()) {
            throw new ConfigException("Invalid TOML: " + parsed.errors().get(0));
        }
        for (String section : SECTIONS) {
            Object table = parsed.get(section);
            if (table != null && !(table instanceof TomlTable)) {
                throw new ConfigException("Invalid type for section [" + section + "]: expected a TOML table.");
            }
        }
        Map<String, Object> parsedValues = defaults();
        boolean missingKeys = false;
        for (Map.Entry<String, Setting> entry : SETTINGS.entrySet()) {
            String key = entry.getKey();
            Object rawValue = parsed.get(List.of(entry.getValue().section(), entry.getValue().shortName()));
            if (rawValue == null) {
                missingKeys = true;
                continue;
            }
            parsedValues.put(key, validate(entry.getValue(), rawValue));
        }
        return new ParsedConfig(Collections.unmodifiableMap(parsedValues), missingKeys);
    }

    private Object parseCommandValue(Setting setting, String rawValue) throws ConfigException {
        String trimmed = rawValue.trim();
        Object parsed;
        switch (setting.kind()) {
            case BOOLEAN -> {
                if (!trimmed.equals("true") && !trimmed.equals("false")) {
                    throw wrongType(setting, "true or false");
                }
                parsed = Boolean.valueOf(trimmed);
            }
            case INTEGER -> {
                try {
                    parsed = Long.valueOf(trimmed);
                } catch (NumberFormatException exception) {
                    throw wrongType(setting, "a whole number");
                }
            }
            case DECIMAL -> {
                try {
                    parsed = Double.valueOf(trimmed);
                } catch (NumberFormatException exception) {
                    throw wrongType(setting, "a number");
                }
            }
            case STRING -> {
                // Accept the value with or without TOML quotes.
                if (trimmed.length() >= 2 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
                    TomlParseResult quoted = Toml.parse("value = " + trimmed);
                    if (!quoted.errors().isEmpty()) {
                        throw new ConfigException("Invalid value for " + setting.key() + ": " + quoted.errors().get(0));
                    }
                    parsed = quoted.getString("value");
                } else {
                    parsed = trimmed;
                }
            }
            case CHOICE -> parsed = trimmed;
            case STRING_LIST -> {
                TomlParseResult listResult = Toml.parse("value = " + trimmed);
                if (!listResult.errors().isEmpty()) {
                    throw new ConfigException("Invalid value for " + setting.key() + ": " + listResult.errors().get(0));
                }
                return validate(setting, listResult.getArray("value"));
            }
            default -> throw new IllegalStateException("Unsupported config value kind");
        }
        return validate(setting, parsed);
    }

    private Object validate(Setting setting, Object value) throws ConfigException {
        switch (setting.kind()) {
            case BOOLEAN -> {
                if (!(value instanceof Boolean)) {
                    throw wrongType(setting, "true or false");
                }
            }
            case INTEGER -> {
                if (!(value instanceof Long number)) {
                    throw wrongType(setting, "a whole number");
                }
                if (number < setting.minimum() || number > setting.maximum()) {
                    throw new ConfigException("Value for " + setting.key() + " must be between "
                            + (long) setting.minimum() + " and " + (long) setting.maximum() + ".");
                }
            }
            case DECIMAL -> {
                if (!(value instanceof Number number)) {
                    throw wrongType(setting, "a number");
                }
                double decimal = number.doubleValue();
                if (Double.isNaN(decimal) || decimal < setting.minimum() || decimal > setting.maximum()) {
                    throw new ConfigException("Value for " + setting.key() + " must be between "
                            + trimNumber(setting.minimum()) + " and " + trimNumber(setting.maximum()) + ".");
                }
                return decimal;
            }
            case STRING -> {
                if (!(value instanceof String)) {
                    throw wrongType(setting, "text");
                }
            }
            case CHOICE -> {
                if (!(value instanceof String choice)) {
                    throw wrongType(setting, "one of: " + String.join(", ", setting.choices()));
                }
                if (!setting.choices().contains(choice)) {
                    throw new ConfigException("Invalid value for " + setting.key() + ": " + choice
                            + ". Expected one of: " + String.join(", ", setting.choices()) + ".");
                }
            }
            case STRING_LIST -> {
                if (!(value instanceof TomlArray array)) {
                    throw wrongType(setting, "a list in square brackets");
                }
                List<String> strings = new ArrayList<>();
                for (int index = 0; index < array.size(); index++) {
                    Object item = array.get(index);
                    if (!(item instanceof String text)) {
                        throw new ConfigException("Every entry in " + setting.key() + " must be text in quotes.");
                    }
                    if (setting.listFormat() != null && !text.matches(setting.listFormat())) {
                        throw new ConfigException("Invalid entry in " + setting.key() + ": " + text
                                + " (expected " + setting.listExample() + ")");
                    }
                    strings.add(text);
                }
                return List.copyOf(strings);
            }
            default -> throw new IllegalStateException("Unsupported config value kind");
        }
        return value;
    }

    private static String trimNumber(double value) {
        return value == Math.rint(value) && Math.abs(value) < 1e15 ? String.valueOf((long) value) : String.valueOf(value);
    }

    private ConfigException wrongType(Setting setting, String expected) {
        return new ConfigException("Invalid type for " + setting.key() + ": expected " + expected + ".");
    }

    private void write(Map<String, Object> updated) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, file.getFileName().toString(), ".tmp");
        try {
            Files.writeString(temporary, serialize(updated), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private String serialize(Map<String, Object> currentValues) {
        StringBuilder output = new StringBuilder();
        output.append("# ").append(GadgetSatchel.MOD_NAME).append(" settings.\n")
                .append("# Change a value here and run /").append(GadgetSatchel.MOD_ID)
                .append(" reload, or use /").append(GadgetSatchel.MOD_ID).append(" set <key> <value> in game.\n");
        String section = null;
        for (Setting setting : SETTINGS.values()) {
            if (!setting.section().equals(section)) {
                section = setting.section();
                output.append('\n').append('[').append(section).append("]\n");
            }
            output.append("# ").append(setting.comment()).append('\n')
                    .append(setting.shortName()).append(" = ")
                    .append(formatTomlValue(currentValues.get(setting.key())))
                    .append("\n\n");
        }
        return output.toString();
    }

    private static String formatTomlValue(Object value) {
        if (value instanceof String string) {
            return "\"" + string.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
        }
        if (value instanceof List<?> list) {
            return formatArray(list);
        }
        if (value instanceof Double decimal) {
            return decimal == Math.rint(decimal) ? String.format(java.util.Locale.ROOT, "%.1f", decimal)
                    : String.valueOf(decimal);
        }
        return String.valueOf(value);
    }

    private static String formatArray(List<?> values) {
        List<String> formatted = new ArrayList<>();
        for (Object value : values) {
            formatted.add(formatTomlValue(value));
        }
        return "[" + String.join(", ", formatted) + "]";
    }

    private static Map<String, Object> defaults() {
        Map<String, Object> defaults = new LinkedHashMap<>();
        for (Setting setting : SETTINGS.values()) {
            defaults.put(setting.key(), setting.defaultValue());
        }
        return defaults;
    }

    private static Map<String, Setting> createSettings() {
        Builder b = new Builder();
        for (FeatureSettings feature : FeatureSettings.ALL) {
            feature.define(b);
        }
        return Collections.unmodifiableMap(b.settings);
    }

    /** Adds settings for one section. Each feature defines its own section. */
    public static final class Builder {
        private final Map<String, Setting> settings = new LinkedHashMap<>();
        private String section = "general";

        public Builder section(String name) {
            section = name;
            return this;
        }

        public Builder bool(String name, boolean value, String comment) {
            return add(new Setting(section, name, Kind.BOOLEAN, value, 0, 0, Set.of(), null, null, comment));
        }

        public Builder integer(String name, long value, long minimum, long maximum, String comment) {
            return add(new Setting(section, name, Kind.INTEGER, value, minimum, maximum, Set.of(), null, null, comment));
        }

        public Builder decimal(String name, double value, double minimum, double maximum, String comment) {
            return add(new Setting(section, name, Kind.DECIMAL, value, minimum, maximum, Set.of(), null, null, comment));
        }

        public Builder string(String name, String value, String comment) {
            return add(new Setting(section, name, Kind.STRING, value, 0, 0, Set.of(), null, null, comment));
        }

        public Builder choice(String name, String value, Set<String> choices, String comment) {
            return add(new Setting(section, name, Kind.CHOICE, value, 0, 0, choices, null, null, comment));
        }

        public Builder list(String name, List<String> value, String format, String example, String comment) {
            return add(new Setting(section, name, Kind.STRING_LIST, List.copyOf(value), 0, 0, Set.of(), format, example, comment));
        }

        private Builder add(Setting setting) {
            settings.put(setting.key(), setting);
            return this;
        }
    }

    private enum Kind {
        BOOLEAN,
        INTEGER,
        DECIMAL,
        STRING,
        CHOICE,
        STRING_LIST
    }

    private record Setting(
            String section,
            String shortName,
            Kind kind,
            Object defaultValue,
            double minimum,
            double maximum,
            Set<String> choices,
            String listFormat,
            String listExample,
            String comment
    ) {
        String key() {
            return section + "." + shortName;
        }
    }

    private record ParsedConfig(Map<String, Object> values, boolean missingKeys) {
    }
}
