package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.GrapplingHookSettings;
import io.github.odieusg.gadgetsatchel.core.OreDetectorSettings;
import io.github.odieusg.gadgetsatchel.core.RecipeBook;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Wires each item on Paper: listeners, recipes, the tick and the give command. */
final class PaperFeatures {
    private final ConfigManager config;
    private final PaperParachute parachute;
    private final PaperOreDetector detector;
    private final PaperGrapplingHook hook;
    private final PaperSleepingBag bag;
    private final PaperJetpack jetpack;
    private final PaperNetherCompass compass;

    PaperFeatures(PaperEntrypoint plugin, ConfigManager config) {
        this.config = config;
        parachute = new PaperParachute(config);
        detector = new PaperOreDetector(config);
        hook = new PaperGrapplingHook(config);
        bag = new PaperSleepingBag(config);
        jetpack = new PaperJetpack(config, parachute);
        parachute.setJetpack(jetpack);
        compass = new PaperNetherCompass(config);
        PaperFireballShield deflector = new PaperFireballShield(config);
        PaperPetUnit petUnit = new PaperPetUnit(config);
        PaperCreatureCatcher catcher = new PaperCreatureCatcher(config);
        PaperWorkstations workstations = new PaperWorkstations(config, parachute);
        workstations.addCraftingRule((recipe, matrix) -> {
            if (!recipe.equals("parachute")) {
                return null;
            }
            var settings = new io.github.odieusg.gadgetsatchel.core.ParachuteSettings(config);
            return settings.enabled() && settings.recipe() ? PaperItems.create(GadgetKind.PARACHUTE, 0) : new ItemStack(Material.AIR);
        });
        workstations.addCraftingRule(detector::craft);
        workstations.addCraftingRule(hook::craft);
        workstations.addCraftingRule(bag::craft);
        workstations.addCraftingRule(jetpack::craft);
        workstations.addCraftingRule(compass::craft);
        workstations.addCraftingRule(deflector::craft);
        workstations.addCraftingRule(petUnit::craft);
        workstations.addCraftingRule(catcher::craft);
        workstations.addAnvilRule(deflector::anvil);
        workstations.addAnvilRule(hook::anvil);
        workstations.addAnvilRule(jetpack::anvil);
        var events = plugin.getServer().getPluginManager();
        events.registerEvents(parachute, plugin);
        events.registerEvents(hook, plugin);
        events.registerEvents(bag, plugin);
        events.registerEvents(jetpack, plugin);
        events.registerEvents(compass, plugin);
        events.registerEvents(deflector, plugin);
        events.registerEvents(petUnit, plugin);
        events.registerEvents(catcher, plugin);
        events.registerEvents(workstations, plugin);
        events.registerEvents(new org.bukkit.event.Listener() {
            @org.bukkit.event.EventHandler
            public void onQuit(org.bukkit.event.player.PlayerQuitEvent event) {
                detector.forget(event.getPlayer());
            }
        }, plugin);
        registerRecipes();
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
        plugin.addSubcommand(parachute.command());
        plugin.addSubcommand(giveCommand());
    }

    /** Players whose recipe book is up to date, and the config generation it matches. */
    private final Set<UUID> bookUpToDate = new HashSet<>();
    private int bookGeneration = -1;

    private void tick() {
        var players = Bukkit.getOnlinePlayers();
        int generation = config.generation();
        if (generation != bookGeneration) {
            bookGeneration = generation;
            bookUpToDate.clear();
        }
        compass.tick();
        bookUpToDate.retainAll(players.stream().map(Player::getUniqueId).toList());
        for (Player player : players) {
            if (bookUpToDate.add(player.getUniqueId())) {
                updateBook(player);
            }
            jetpack.tick(player);
            parachute.tick(player);
        }
        detector.tickAll(players);
        hook.tickAll(players);
        bag.tickAll(players);
    }

    /** Shows the player our recipes in their recipe book, or takes out the ones that are turned off. */
    private void updateBook(Player player) {
        List<NamespacedKey> shown = new ArrayList<>();
        List<NamespacedKey> hidden = new ArrayList<>();
        for (Map.Entry<String, Boolean> entry : RecipeBook.entries(config).entrySet()) {
            (entry.getValue() ? shown : hidden).add(PaperItems.key(entry.getKey()));
        }
        player.discoverRecipes(shown);
        player.undiscoverRecipes(hidden);
    }

    void stop() {
        hook.stopAll();
    }

    ItemStack prepare(ItemStack stack) {
        GadgetKind kind = PaperItems.kind(stack);
        if (kind == GadgetKind.ORE_DETECTOR) {
            return PaperOreDetector.prepare(stack, new OreDetectorSettings(config));
        }
        if (kind == GadgetKind.GRAPPLING_HOOK) {
            return PaperGrapplingHook.prepare(stack, new GrapplingHookSettings(config));
        }
        if (kind == GadgetKind.NETHER_COMPASS) {
            return PaperNetherCompass.prepare(stack, new io.github.odieusg.gadgetsatchel.core.NetherCompassSettings(config));
        }
        if (kind == GadgetKind.CREATURE_CATCHER) {
            return PaperCreatureCatcher.prepare(stack);
        }
        if (kind == GadgetKind.PET_UNIT) {
            return PaperPetUnit.prepare(stack);
        }
        if (kind == GadgetKind.FUEL_CELL) {
            return PaperJetpack.prepareFuelCell(stack, new io.github.odieusg.gadgetsatchel.core.JetpackSettings(config));
        }
        return stack;
    }

    private void registerRecipes() {
        ItemStack parachutePreview = PaperItems.create(GadgetKind.PARACHUTE, 0);
        PaperRecipes.shaped("parachute", parachutePreview, new String[] {"MSM", "SLS", "MSM"},
                Map.of('M', Material.PHANTOM_MEMBRANE, 'S', Material.STRING, 'L', Material.LEATHER));
        ItemStack detectorPreview = PaperItems.create(GadgetKind.ORE_DETECTOR, 0);
        PaperRecipes.shaped("ore_detector", detectorPreview, new String[] {" T ", "ICI", "IRI"},
                Map.of('T', Material.REDSTONE_TORCH, 'I', Material.IRON_INGOT, 'C', Material.COMPASS, 'R', Material.REDSTONE));
        for (int dust = 1; dust <= 8; dust++) {
            PaperRecipes.shapeless("ore_detector_refill_dust_" + dust, detectorPreview.clone(),
                    Map.of(Material.FIREWORK_STAR, 1, Material.REDSTONE, dust));
        }
        PaperRecipes.shapeless("ore_detector_refill_block", detectorPreview.clone(),
                Map.of(Material.FIREWORK_STAR, 1, Material.REDSTONE_BLOCK, 1));
        PaperRecipes.shaped("grappling_hook", PaperItems.create(GadgetKind.GRAPPLING_HOOK, 0),
                new String[] {"  I", "STI", "LSI"},
                Map.of('I', Material.IRON_INGOT, 'S', Material.STRING, 'T', Material.TRIPWIRE_HOOK, 'L', Material.LEAD));
        for (int color = 0; color < GadgetKind.COLORS.size(); color++) {
            String name = GadgetKind.COLORS.get(color);
            Material wool = Material.matchMaterial("minecraft:" + name + "_wool");
            PaperRecipes.shaped("sleeping_bag_" + name, PaperItems.create(GadgetKind.SLEEPING_BAG, color),
                    new String[] {"WWW", "LLL"}, Map.of('W', wool, 'L', Material.LEATHER));
        }
        PaperRecipes.shaped("jetpack", PaperItems.create(GadgetKind.JETPACK, 0), new String[] {"IRI", "IHI", "B B"},
                Map.of('I', Material.IRON_INGOT, 'R', Material.REDSTONE_BLOCK, 'H', Material.HOPPER, 'B', Material.BLAZE_ROD));
        PaperRecipes.shapeless("fuel_cell", PaperItems.create(GadgetKind.FUEL_CELL, 0),
                Map.of(Material.GLASS_BOTTLE, 1, Material.GHAST_TEAR, 1, Material.BLAZE_POWDER, 4));
        PaperRecipes.shaped("nether_compass", PaperItems.create(GadgetKind.NETHER_COMPASS, 0), new String[] {"QPQ", "BCB", "QBQ"},
                Map.of('Q', Material.QUARTZ, 'P', Material.ENDER_PEARL, 'B', Material.BLAZE_POWDER, 'C', Material.COMPASS));
        PaperRecipes.shaped("fireball_deflector", PaperItems.create(GadgetKind.FIREBALL_DEFLECTOR, 0), new String[] {"MMM", "MBM", "MMM"},
                Map.of('M', Material.MAGMA_CREAM, 'B', Material.BLAZE_ROD));
        PaperRecipes.shaped("pet_containment_unit", PaperItems.create(GadgetKind.PET_UNIT, 0), new String[] {"IGI", "GPG", "IGI"},
                Map.of('I', Material.IRON_INGOT, 'G', Material.GLASS, 'P', Material.ENDER_PEARL));
        PaperRecipes.shaped("creature_catcher", PaperItems.create(GadgetKind.CREATURE_CATCHER, 0), new String[] {"OGO", "GEG", "OGO"},
                Map.of('O', Material.GOLD_INGOT, 'G', Material.GLASS, 'E', Material.ENDER_EYE));
    }

    private PaperEntrypoint.PaperSubcommand giveCommand() {
        return new PaperEntrypoint.PaperSubcommand() {
            public String name() {
                return "give";
            }

            public boolean everyone() {
                return false;
            }

            public void run(CommandSender sender, String[] arguments) {
                if (arguments.length < 2) {
                    sender.sendMessage(Component.text("Usage: /gadgetsatchel give <player> <item> [color] [amount]"));
                    return;
                }
                Player target = Bukkit.getPlayerExact(arguments[0]);
                GadgetKind kind = GadgetKind.byId(arguments[1]);
                if (target == null || kind == null) {
                    sender.sendMessage(Component.text(target == null ? "No player named " + arguments[0] : "Unknown item " + arguments[1]));
                    return;
                }
                int color = 0;
                int next = 2;
                if (kind.colored() && arguments.length > next && GadgetKind.colorIndex(arguments[next]) >= 0) {
                    color = GadgetKind.colorIndex(arguments[next]);
                    next++;
                }
                // An optional amount at the end (1 to 64); left off, it's 1.
                int amount = 1;
                if (arguments.length > next) {
                    try {
                        amount = Integer.parseInt(arguments[next]);
                    } catch (NumberFormatException exception) {
                        amount = -1;
                    }
                    if (amount < 1 || amount > 64) {
                        sender.sendMessage(Component.text("The amount has to be a number from 1 to 64"));
                        return;
                    }
                }
                int left = amount;
                while (left > 0) {
                    ItemStack stack = prepare(PaperItems.create(kind, color));
                    int count = Math.min(left, stack.getMaxStackSize());
                    stack.setAmount(count);
                    left -= count;
                    for (ItemStack over : target.getInventory().addItem(stack).values()) {
                        target.getWorld().dropItem(target.getLocation(), over);
                    }
                }
                String name = kind.colored() ? GadgetKind.colorName(color) + " " + kind.displayName() : kind.displayName();
                sender.sendMessage(Component.text("Gave " + amount + " " + name + " to " + target.getName()));
            }

            public List<String> complete(CommandSender sender, String[] arguments) {
                if (arguments.length == 1) {
                    List<String> names = new ArrayList<>();
                    Bukkit.getOnlinePlayers().forEach(p -> names.add(p.getName()));
                    return PaperEntrypoint.filter(names, arguments[0]);
                }
                if (arguments.length == 2) {
                    List<String> ids = new ArrayList<>();
                    for (GadgetKind kind : GadgetKind.values()) {
                        ids.add(kind.id());
                    }
                    return PaperEntrypoint.filter(ids, arguments[1]);
                }
                if (arguments.length == 3 && GadgetKind.byId(arguments[1]) != null && GadgetKind.byId(arguments[1]).colored()) {
                    return PaperEntrypoint.filter(GadgetKind.COLORS, arguments[2]);
                }
                if (arguments.length == 3 || arguments.length == 4 && GadgetKind.byId(arguments[1]) != null
                        && GadgetKind.byId(arguments[1]).colored()) {
                    return PaperEntrypoint.filter(List.of("1", "16", "64"), arguments[arguments.length - 1]);
                }
                return List.of();
            }
        };
    }
}
