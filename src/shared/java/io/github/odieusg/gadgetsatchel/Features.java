package io.github.odieusg.gadgetsatchel;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.odieusg.gadgetsatchel.bag.SleepingBag;
import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GrapplingHookSettings;
import io.github.odieusg.gadgetsatchel.core.OreDetectorSettings;
import io.github.odieusg.gadgetsatchel.detector.OreDetector;
import io.github.odieusg.gadgetsatchel.hook.GrapplingHook;
import io.github.odieusg.gadgetsatchel.jetpack.Jetpack;
import io.github.odieusg.gadgetsatchel.compass.NetherCompass;
import io.github.odieusg.gadgetsatchel.core.NetherCompassSettings;
import io.github.odieusg.gadgetsatchel.core.JetpackSettings;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.ParachuteSettings;
import io.github.odieusg.gadgetsatchel.item.GadgetItems;
import io.github.odieusg.gadgetsatchel.item.Recipes;
import io.github.odieusg.gadgetsatchel.item.Workstations;
import io.github.odieusg.gadgetsatchel.parachute.Parachute;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;

/** Wires each item's commands, recipes and workstation rules. */
public final class Features {
    private Features() {
    }

    public static void register() {
        // Parachute
        Workstations.addCraftingRule((result, grid) -> {
            if (!"parachute".equals(Recipes.marker(result))) {
                return null;
            }
            ParachuteSettings settings = new ParachuteSettings(GadgetSatchelRuntime.config());
            return settings.enabled() && settings.recipe() ? GadgetItems.create(GadgetKind.PARACHUTE, 0) : ItemStack.EMPTY;
        });
        GadgetSatchelCommands.addSubcommands(root -> root.then(Commands.literal("parachute")
                .then(Commands.literal("auto")
                        .then(Commands.literal("on").executes(context -> autoOpen(context, true)))
                        .then(Commands.literal("off").executes(context -> autoOpen(context, false))))));

        // Ore detector
        Workstations.addCraftingRule((result, grid) -> OreDetector.craft(result, grid, GadgetSatchelRuntime.config()));

        // Grappling hook
        GrapplingHook.register();

        // Sleeping bag
        SleepingBag.register();

        // Jetpack
        Jetpack.register();

        // Nether compass
        NetherCompass.register();

        // Fireball deflector (shield upgrade)
        io.github.odieusg.gadgetsatchel.shield.FireballShield.register();

        // Pet containment unit
        io.github.odieusg.gadgetsatchel.pet.PetUnit.register();

        // Creature catcher
        io.github.odieusg.gadgetsatchel.pet.CreatureCatcher.register();

        // Admin: give any item.
        GadgetSatchelCommands.addSubcommands(root -> {
            LiteralArgumentBuilder<CommandSourceStack> give = Commands.literal("give").requires(Compat.operatorRequirement());
            var targets = Commands.argument("targets", EntityArgument.players());
            for (GadgetKind kind : GadgetKind.values()) {
                // An optional amount at the end (1 to 64); left off, it's 1.
                var literal = Commands.literal(kind.id()).executes(context -> give(context, kind, 0, 1))
                        .then(Commands.argument("amount", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 64))
                                .executes(context -> give(context, kind, 0,
                                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(context, "amount"))));
                if (kind.colored()) {
                    for (int color = 0; color < GadgetKind.COLORS.size(); color++) {
                        int chosen = color;
                        literal.then(Commands.literal(GadgetKind.COLORS.get(color))
                                .executes(context -> give(context, kind, chosen, 1))
                                .then(Commands.argument("amount", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 64))
                                        .executes(context -> give(context, kind, chosen,
                                                com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(context, "amount")))));
                    }
                }
                targets.then(literal);
            }
            root.then(give.then(targets));
        });
    }

    private static int autoOpen(CommandContext<CommandSourceStack> context, boolean on) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Parachute.setAutoOpen(player, on);
        context.getSource().sendSuccess(() -> Component.literal("Parachute auto-open is " + (on ? "on" : "off")
                + " for you." + (on ? "" : " Jump while falling to open it yourself.")), false);
        return 1;
    }

    private static int give(CommandContext<CommandSourceStack> context, GadgetKind kind, int color, int amount)
            throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            // Stackable items (fuel cells) go in as stacks; the others one by one.
            int left = amount;
            while (left > 0) {
                ItemStack stack = Items.prepare(GadgetItems.create(kind, color));
                int count = Math.min(left, stack.getMaxStackSize());
                stack.setCount(count);
                left -= count;
                player.getInventory().add(stack);
                if (!stack.isEmpty()) {
                    Compat.dropFrom(player, stack);
                }
            }
        }
        String name = kind.colored() ? GadgetKind.colorName(color) + " " + kind.displayName() : kind.displayName();
        context.getSource().sendSuccess(() -> Component.literal("Gave " + amount + " " + name + " to " + players.size()
                + (players.size() == 1 ? " player" : " players")), true);
        return players.size();
    }

    /** Fills in per-item details a fresh item needs (battery, durability). Items add theirs here. */
    public static final class Items {
        private Items() {
        }

        public static ItemStack prepare(ItemStack stack) {
            ConfigManager config = GadgetSatchelRuntime.config();
            GadgetKind kind = GadgetItems.kind(stack);
            if (kind == GadgetKind.ORE_DETECTOR) {
                return OreDetector.prepare(stack, new OreDetectorSettings(config));
            }
            if (kind == GadgetKind.GRAPPLING_HOOK) {
                return GrapplingHook.prepare(stack, new GrapplingHookSettings(config));
            }
            if (kind == GadgetKind.NETHER_COMPASS) {
                return NetherCompass.prepare(stack, new NetherCompassSettings(config));
            }
            if (kind == GadgetKind.CREATURE_CATCHER) {
                return io.github.odieusg.gadgetsatchel.pet.CreatureCatcher.prepare(stack);
            }
            if (kind == GadgetKind.PET_UNIT) {
                return io.github.odieusg.gadgetsatchel.pet.PetUnit.prepare(stack);
            }
            if (kind == GadgetKind.FUEL_CELL) {
                return Jetpack.prepareFuelCell(stack, new JetpackSettings(config));
            }
            return stack;
        }
    }
}
