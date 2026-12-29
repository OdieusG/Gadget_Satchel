package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.NetherCompassSettings;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.generator.structure.Structure;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.StructureSearchResult;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The Nether compass on Paper. Same rules as the mod: see NetherCompass in the shared code. */
final class PaperNetherCompass implements Listener {
    static final NamespacedKey LOOKING_FOR = PaperItems.key("looking_for");

    private final ConfigManager config;
    private final Map<UUID, Long> lastSearch = new HashMap<>();
    private long ticks;

    PaperNetherCompass(ConfigManager config) {
        this.config = config;
    }

    void tick() {
        ticks++;
    }

    ItemStack craft(String recipe, ItemStack[] matrix) {
        if (!recipe.equals("nether_compass")) {
            return null;
        }
        NetherCompassSettings settings = new NetherCompassSettings(config);
        return settings.enabled() && settings.recipe()
                ? prepare(PaperItems.create(GadgetKind.NETHER_COMPASS, 0), settings) : new ItemStack(Material.AIR);
    }

    static ItemStack prepare(ItemStack stack, NetherCompassSettings settings) {
        PaperItems.edit(stack, meta -> PaperItems.setLoreLine(meta, NetherCompassSettings.HINT_PREFIX,
                PaperItems.line(NetherCompassSettings.hint(lookingFor(stack), settings.blazePowderPerSearch()))));
        return stack;
    }

    private static String lookingFor(ItemStack stack) {
        if (!stack.hasItemMeta()) {
            return "";
        }
        String value = stack.getItemMeta().getPersistentDataContainer().get(LOOKING_FOR, PersistentDataType.STRING);
        return value == null ? "" : value;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        ItemStack stack = event.getItem();
        if (!PaperItems.is(stack, GadgetKind.NETHER_COMPASS)) {
            return;
        }
        Player player = event.getPlayer();
        Block block = event.getClickedBlock();
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && block != null) {
            if (block.getType() == Material.LODESTONE) {
                // Never becomes a lodestone compass; resend the inventory the client guessed wrong.
                event.setCancelled(true);
                player.updateInventory();
                return;
            }
            if (block.getType().isInteractable() && !player.isSneaking()) {
                return; // the block's own use (a chest, a door) comes first, like vanilla
            }
        } else if (event.getAction() != Action.RIGHT_CLICK_AIR) {
            return;
        }
        event.setCancelled(true);
        // The event's item is a copy: edit it, then put it back in the hand it came from.
        if (search(player, stack, event.getHand()) && event.getHand() != null) {
            player.getInventory().setItem(event.getHand(), stack);
        }
    }

    /** True when the compass changed. */
    private boolean search(Player player, ItemStack stack, org.bukkit.inventory.EquipmentSlot hand) {
        NetherCompassSettings settings = new NetherCompassSettings(config);
        if (!settings.enabled()) {
            return false;
        }
        Long last = lastSearch.get(player.getUniqueId());
        if (last != null && ticks - last < Math.max(2, settings.cooldownTicks())) {
            return false;
        }
        lastSearch.put(player.getUniqueId(), ticks);
        World world = player.getWorld();
        if (world.getEnvironment() != World.Environment.NETHER) {
            player.sendActionBar(Component.text("The Nether compass only works in the Nether"));
            return false;
        }
        int cost = player.getGameMode() == GameMode.CREATIVE ? 0 : settings.blazePowderPerSearch();
        if (countPowder(player) < cost) {
            player.sendActionBar(Component.text("A search needs " + cost + " blaze powder"));
            return false;
        }
        String next = NetherCompassSettings.next(lookingFor(stack));
        Structure structure = next.equals("bastion") ? Structure.BASTION_REMNANT : Structure.FORTRESS;
        StructureSearchResult result = world.locateNearestStructure(player.getLocation(), structure, settings.searchRegions(), true);
        Location found = result == null ? null : result.getLocation();
        String label = NetherCompassSettings.label(next);
        if (hand != null) {
            PaperItems.useOne(player, hand, stack); // a compass that has searched points its own way
        }
        PaperItems.edit(stack, meta -> {
            meta.getPersistentDataContainer().set(LOOKING_FOR, PersistentDataType.STRING, next);
            PaperItems.setLoreLine(meta, NetherCompassSettings.HINT_PREFIX,
                    PaperItems.line(NetherCompassSettings.hint(next, settings.blazePowderPerSearch())));
            PaperItems.setLoreLine(meta, NetherCompassSettings.TARGET_PREFIX,
                    found == null ? null : PaperItems.line(NetherCompassSettings.TARGET_PREFIX + " a " + label));
            if (meta instanceof CompassMeta compass) {
                compass.setLodestone(found);
                compass.setLodestoneTracked(false);
            }
            meta.setEnchantmentGlintOverride(false);
        });
        if (found == null) {
            player.sendActionBar(Component.text("No undiscovered " + label + " within " + settings.searchRadius() + " blocks"));
            player.playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.5f, 1.4f);
            return true;
        }
        takePowder(player, cost);
        player.sendActionBar(Component.text("Pointing to the nearest undiscovered " + label));
        player.playSound(player.getLocation(), Sound.ITEM_LODESTONE_COMPASS_LOCK, 1.0f, 0.8f);
        return true;
    }

    private static boolean isPowder(ItemStack stack) {
        return stack != null && stack.getType() == Material.BLAZE_POWDER && !PaperItems.ours(stack);
    }

    private static int countPowder(Player player) {
        int count = 0;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (isPowder(stack)) {
                count += stack.getAmount();
            }
        }
        return count;
    }

    private static void takePowder(Player player, int amount) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length && amount > 0; slot++) {
            ItemStack stack = contents[slot];
            if (isPowder(stack)) {
                int taken = Math.min(amount, stack.getAmount());
                stack.setAmount(stack.getAmount() - taken);
                player.getInventory().setItem(slot, stack.getAmount() > 0 ? stack : null);
                amount -= taken;
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastSearch.remove(event.getPlayer().getUniqueId());
    }
}
