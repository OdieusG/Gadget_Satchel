package io.github.odieusg.gadgetsatchel;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.ConfigException;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import io.github.odieusg.gadgetsatchel.pack.PackSender;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * /gadgetsatchel. Operators get set, reload and pack; each item can add its own subcommands
 * (some open to every player, like turning parachute auto-open on or off).
 */
public final class GadgetSatchelCommands {
    /** Extra subcommands added by items. */
    private static final List<Consumer<LiteralArgumentBuilder<CommandSourceStack>>> EXTRAS = new ArrayList<>();

    private GadgetSatchelCommands() {
    }

    public static void addSubcommands(Consumer<LiteralArgumentBuilder<CommandSourceStack>> extra) {
        EXTRAS.add(extra);
    }

    public static void register(
            CommandDispatcher<CommandSourceStack> dispatcher,
            ConfigManager config,
            Consumer<String> logger
    ) {
        LiteralArgumentBuilder<CommandSourceStack> setCommand = Commands.literal("set")
                .requires(Compat.operatorRequirement());
        for (String key : ConfigManager.keys()) {
            setCommand.then(Commands.literal(key)
                    .executes(context -> show(context.getSource(), config, key))
                    .then(Commands.argument("value", Compat.greedyString())
                            .executes(context -> set(
                                    context.getSource(),
                                    config,
                                    logger,
                                    key,
                                    context.getArgument("value", String.class)
                            ))));
        }
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(GadgetSatchel.MOD_ID)
                .then(setCommand)
                .then(Commands.literal("reload")
                        .requires(Compat.operatorRequirement())
                        .executes(context -> reload(context.getSource(), config)))
                .then(Commands.literal("pack")
                        .requires(Compat.operatorRequirement())
                        .executes(context -> {
                            context.getSource().sendSuccess(() -> Component.literal(PackSender.status(config)), false);
                            return 1;
                        }));
        for (Consumer<LiteralArgumentBuilder<CommandSourceStack>> extra : EXTRAS) {
            extra.accept(root);
        }
        dispatcher.register(root);
    }

    private static int show(CommandSourceStack source, ConfigManager config, String key) {
        String value = ConfigManager.displayValue(config.get(key));
        source.sendSuccess(() -> Component.literal(key + " = " + value + "  (" + ConfigManager.describe(key) + ")"), false);
        return 1;
    }

    private static int set(
            CommandSourceStack source,
            ConfigManager config,
            Consumer<String> logger,
            String key,
            String value
    ) {
        if (!Compat.isOperator(source)) {
            source.sendFailure(Component.literal("You do not have permission to use this command."));
            return 0;
        }
        try {
            Object newValue = config.set(key, value);
            String displayedValue = ConfigManager.displayValue(newValue);
            logger.accept(GadgetSatchel.MOD_NAME + " config: " + key + " = " + displayedValue);
            source.sendSuccess(() -> Component.literal(key + " = " + displayedValue), false);
            return 1;
        } catch (ConfigException | IOException exception) {
            source.sendFailure(Component.literal(exception.getMessage()));
            return 0;
        }
    }

    private static int reload(CommandSourceStack source, ConfigManager config) {
        if (!Compat.isOperator(source)) {
            source.sendFailure(Component.literal("You do not have permission to use this command."));
            return 0;
        }
        try {
            int changed = config.reload();
            source.sendSuccess(() -> Component.literal("Reloaded " + GadgetSatchel.MOD_NAME + " config; "
                    + changed + " values changed."), false);
            return 1;
        } catch (ConfigException | IOException exception) {
            source.sendFailure(Component.literal(exception.getMessage()));
            return 0;
        }
    }
}
