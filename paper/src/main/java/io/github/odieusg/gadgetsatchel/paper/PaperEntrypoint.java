package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigException;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class PaperEntrypoint extends JavaPlugin implements TabExecutor {
    private ConfigManager config;
    private PaperPack pack;
    private PaperFeatures features;
    private final List<PaperSubcommand> subcommands = new ArrayList<>();

    /** A subcommand an item adds, like /gadgetsatchel parachute auto off. */
    public interface PaperSubcommand {
        String name();

        /** True when anyone may use it, not only operators. */
        boolean everyone();

        void run(CommandSender sender, String[] arguments);

        List<String> complete(CommandSender sender, String[] arguments);
    }

    @Override
    public void onEnable() {
        getLogger().info(GadgetSatchel.loadMessage("Paper", getServer().getMinecraftVersion()));
        config = new ConfigManager(getDataFolder().toPath().resolve("config.toml"));
        PaperItems.config = config;
        String configError = config.loadOrCreate();
        if (configError != null) {
            getLogger().severe(GadgetSatchel.MOD_NAME + " config could not be loaded, using defaults until it is fixed and reloaded: " + configError);
        }
        pack = new PaperPack(this, config);
        getServer().getPluginManager().registerEvents(pack, this);
        getServer().getScheduler().runTaskTimer(this, pack::ensureServer, 1L, 20L);
        features = new PaperFeatures(this, config);

        PluginCommand command = getCommand(GadgetSatchel.MOD_ID);
        if (command == null) {
            throw new IllegalStateException(GadgetSatchel.MOD_ID + " command is missing from plugin.yml");
        }
        command.setExecutor(this);
        command.setTabCompleter(this);
    }

    @Override
    public void onDisable() {
        if (features != null) {
            features.stop();
        }
        if (pack != null) {
            pack.stopServer();
        }
    }

    public ConfigManager settings() {
        return config;
    }

    public void addSubcommand(PaperSubcommand subcommand) {
        subcommands.add(subcommand);
    }

    private boolean isAdmin(CommandSender sender) {
        return sender.hasPermission(GadgetSatchel.MOD_ID + ".admin");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length >= 1) {
            for (PaperSubcommand subcommand : subcommands) {
                if (subcommand.name().equalsIgnoreCase(arguments[0])) {
                    if (!subcommand.everyone() && !isAdmin(sender)) {
                        sender.sendMessage(Component.text("You do not have permission to use this command."));
                    } else {
                        subcommand.run(sender, Arrays.copyOfRange(arguments, 1, arguments.length));
                    }
                    return true;
                }
            }
        }
        if (!isAdmin(sender)) {
            sender.sendMessage(Component.text("You do not have permission to use this command."));
            return true;
        }
        if (arguments.length == 1 && arguments[0].equalsIgnoreCase("reload")) {
            try {
                int changed = config.reload();
                sender.sendMessage(Component.text("Reloaded " + GadgetSatchel.MOD_NAME + " config; " + changed + " values changed."));
            } catch (ConfigException | IOException exception) {
                sender.sendMessage(Component.text(exception.getMessage()));
            }
            return true;
        }
        if (arguments.length == 1 && arguments[0].equalsIgnoreCase("pack")) {
            sender.sendMessage(Component.text(pack.status()));
            return true;
        }
        if (arguments.length == 2 && arguments[0].equalsIgnoreCase("set")) {
            String key = arguments[1].toLowerCase(Locale.ROOT);
            if (!ConfigManager.keys().contains(key)) {
                sender.sendMessage(Component.text("Unknown config key: " + key));
            } else {
                sender.sendMessage(Component.text(key + " = " + ConfigManager.displayValue(config.get(key))
                        + "  (" + ConfigManager.describe(key) + ")"));
            }
            return true;
        }
        if (arguments.length >= 3 && arguments[0].equalsIgnoreCase("set")) {
            String key = arguments[1].toLowerCase(Locale.ROOT);
            String value = String.join(" ", Arrays.copyOfRange(arguments, 2, arguments.length));
            try {
                Object newValue = config.set(key, value);
                String shown = ConfigManager.displayValue(newValue);
                getLogger().info(GadgetSatchel.MOD_NAME + " config: " + key + " = " + shown);
                sender.sendMessage(Component.text(key + " = " + shown));
            } catch (ConfigException | IOException exception) {
                sender.sendMessage(Component.text(exception.getMessage()));
            }
            return true;
        }
        List<String> usage = new ArrayList<>(List.of("set <key> <value>", "reload", "pack"));
        for (PaperSubcommand subcommand : subcommands) {
            usage.add(subcommand.name());
        }
        sender.sendMessage(Component.text("Usage: /" + label + " <" + String.join("|", usage) + ">"));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] arguments) {
        boolean admin = isAdmin(sender);
        if (arguments.length == 1) {
            List<String> options = new ArrayList<>();
            if (admin) {
                options.addAll(List.of("set", "reload", "pack"));
            }
            for (PaperSubcommand subcommand : subcommands) {
                if (admin || subcommand.everyone()) {
                    options.add(subcommand.name());
                }
            }
            return filter(options, arguments[0]);
        }
        for (PaperSubcommand subcommand : subcommands) {
            if (subcommand.name().equalsIgnoreCase(arguments[0]) && (admin || subcommand.everyone())) {
                return subcommand.complete(sender, Arrays.copyOfRange(arguments, 1, arguments.length));
            }
        }
        if (!admin) {
            return List.of();
        }
        if (arguments.length == 2 && arguments[0].equalsIgnoreCase("set")) {
            return filter(ConfigManager.keys(), arguments[1]);
        }
        return List.of();
    }

    public static List<String> filter(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(lower)).toList();
    }
}
