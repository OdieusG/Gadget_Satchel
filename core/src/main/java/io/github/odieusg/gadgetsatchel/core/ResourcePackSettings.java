package io.github.odieusg.gadgetsatchel.core;

/** [resource_pack]: the pack that gives the items their own look on vanilla clients. */
public record ResourcePackSettings(ConfigManager config) {
    public static final String SECTION = "resource_pack";
    public static final FeatureSettings DEFINITION = builder -> builder.section(SECTION)
            .bool("enabled", true, "Send the item resource pack to players when they join.")
            .integer("port", 25600, 0, 65535,
                    "Port of the small web server built into the mod that hands out the pack. 0 turns the built-in server off (use url instead). Open this port (TCP) in your firewall/router for players outside your network.")
            .string("public_host", "",
                    "Address players download the pack from. Leave empty to use the same address each player typed to join the server.")
            .string("url", "",
                    "Host the pack yourself instead: full download link to the pack zip (from /gadgetsatchel pack). When set, the built-in server is not used.")
            .string("sha1", "",
                    "SHA-1 of the zip at url. Leave empty when url points to this mod's own pack file.")
            .bool("required", false, "Kick players who decline the pack.")
            .string("prompt", "Gadget Satchel uses this pack to show its items.",
                    "Message shown when the pack is offered.");

    public boolean enabled() {
        return config.bool(SECTION + ".enabled");
    }

    public int port() {
        return config.integer(SECTION + ".port");
    }

    public String publicHost() {
        return config.string(SECTION + ".public_host").trim();
    }

    public String url() {
        return config.string(SECTION + ".url").trim();
    }

    public String sha1() {
        return config.string(SECTION + ".sha1").trim().toLowerCase(java.util.Locale.ROOT);
    }

    public boolean required() {
        return config.bool(SECTION + ".required");
    }

    public String prompt() {
        return config.string(SECTION + ".prompt");
    }

    /**
     * The link a player gets. {@code connectedHost} is the address the player typed to join
     * (may be null). Returns null when there is no way to hand out the pack.
     */
    public String downloadUrl(String connectedHost, String packFileName) {
        if (!url().isEmpty()) {
            return url();
        }
        if (port() == 0) {
            return null;
        }
        String host = publicHost();
        if (host.isEmpty()) {
            host = connectedHost == null || connectedHost.isBlank() ? "localhost" : connectedHost;
        }
        // Strip anything after a NUL (Forge/BungeeCord markers) and an existing port.
        int nul = host.indexOf('\0');
        if (nul >= 0) {
            host = host.substring(0, nul);
        }
        if (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
        }
        if (host.contains(":") && !host.startsWith("[")) {
            if (host.chars().filter(ch -> ch == ':').count() == 1) {
                host = host.substring(0, host.indexOf(':'));
            } else {
                host = "[" + host + "]";
            }
        }
        return "http://" + host + ":" + port() + "/" + packFileName;
    }
}
