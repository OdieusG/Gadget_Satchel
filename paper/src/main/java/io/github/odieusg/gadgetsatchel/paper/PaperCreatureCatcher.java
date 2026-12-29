package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.CreatureCatcherSettings;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.AnimalTamer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Fox;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;

/** The creature catcher on Paper. Same rules as the mod: see CreatureCatcher in the shared code. */
final class PaperCreatureCatcher implements Listener {
    static final NamespacedKey CREATURE = PaperItems.key("creature");

    private final ConfigManager config;

    PaperCreatureCatcher(ConfigManager config) {
        this.config = config;
    }

    ItemStack craft(String recipe, ItemStack[] matrix) {
        if (!recipe.equals("creature_catcher")) {
            return null;
        }
        CreatureCatcherSettings settings = new CreatureCatcherSettings(config);
        return settings.enabled() && settings.recipe() ? prepare(PaperItems.create(GadgetKind.CREATURE_CATCHER, 0)) : new ItemStack(Material.AIR);
    }

    static ItemStack prepare(ItemStack stack) {
        PaperItems.edit(stack, meta -> PaperItems.setLoreLine(meta, "Empty", PaperItems.line(CreatureCatcherSettings.EMPTY_LINE)));
        return stack;
    }

    private static String creature(ItemStack stack) {
        return stack.hasItemMeta() ? stack.getItemMeta().getPersistentDataContainer().get(CREATURE, PersistentDataType.STRING) : null;
    }

    /** Someone else's tamed pet (or a fox that trusts someone else). */
    private static boolean someoneElsesPet(Entity entity, UUID player) {
        if (entity instanceof Tameable tameable && tameable.isTamed()) {
            AnimalTamer owner = tameable.getOwner();
            return owner == null || !player.equals(owner.getUniqueId());
        }
        if (entity instanceof Fox fox) {
            AnimalTamer first = fox.getFirstTrustedPlayer();
            AnimalTamer second = fox.getSecondTrustedPlayer();
            boolean trusted = first != null || second != null;
            boolean mine = first != null && player.equals(first.getUniqueId()) || second != null && player.equals(second.getUniqueId());
            return trusted && !mine;
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        EquipmentSlot hand = event.getHand();
        ItemStack stack = player.getInventory().getItem(hand);
        if (!PaperItems.is(stack, GadgetKind.CREATURE_CATCHER)) {
            return;
        }
        event.setCancelled(true);
        CreatureCatcherSettings settings = new CreatureCatcherSettings(config);
        if (!settings.enabled()) {
            return;
        }
        if (creature(stack) != null) {
            player.sendActionBar(Component.text("This catcher already holds a creature"));
            return;
        }
        Entity target = event.getRightClicked();
        if (!(target instanceof LivingEntity living) || target instanceof Player || target.isDead()) {
            return;
        }
        if (target.isInsideVehicle() || !target.getPassengers().isEmpty()) {
            player.sendActionBar(Component.text("It can't go in while something is riding it"));
            return;
        }
        if (!settings.canCatch(target.getType().getKey().toString())) {
            player.sendActionBar(Component.text("The catcher can't hold that one"));
            return;
        }
        if (someoneElsesPet(target, player.getUniqueId())) {
            player.sendActionBar(Component.text("That's someone else's pet"));
            return;
        }
        if (living.isLeashed()) {
            player.sendActionBar(Component.text("Take its lead off first"));
            return;
        }
        org.bukkit.entity.EntitySnapshot snapshot = target.createSnapshot();
        if (snapshot == null) {
            player.sendActionBar(Component.text("The catcher can't hold that one"));
            return;
        }
        String saved = snapshot.getAsString();
        Component name = target.name();
        target.remove();
        PaperItems.useOne(player, hand, stack); // a full unit is its own item
        PaperItems.edit(stack, meta -> {
            meta.getPersistentDataContainer().set(CREATURE, PersistentDataType.STRING, saved);
            meta.setCustomModelData(GadgetKind.CATCHER_FULL_MODEL);
            PaperItems.setLoreLine(meta, "Empty", null);
            PaperItems.setLoreLine(meta, CreatureCatcherSettings.HOLDS_PREFIX, Component.text(CreatureCatcherSettings.HOLDS_PREFIX, NamedTextColor.GRAY)
                    .append(name).decoration(TextDecoration.ITALIC, false));
        });
        player.getInventory().setItem(hand, stack);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.6f);
        player.sendActionBar(Component.text("Caught ").append(name));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlock(PlayerInteractEvent event) {
        ItemStack stack = event.getItem();
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || event.getHand() == null
                || !PaperItems.is(stack, GadgetKind.CREATURE_CATCHER)) {
            return;
        }
        String saved = creature(stack);
        if (saved == null || !new CreatureCatcherSettings(config).enabled()) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        Location where = block.getRelative(event.getBlockFace()).getLocation().add(0.5, 0, 0.5);
        where.setYaw(player.getLocation().getYaw() + 180.0f);
        Entity creature;
        try {
            creature = Bukkit.getEntityFactory().createEntitySnapshot(saved).createEntity(where);
        } catch (RuntimeException exception) {
            creature = null;
        }
        if (creature == null || !creature.isValid() && !creature.spawnAt(where)) {
            player.sendActionBar(Component.text("The creature couldn't be let out"));
            return;
        }
        creature.setFallDistance(0);
        PaperItems.edit(stack, meta -> {
            meta.getPersistentDataContainer().remove(CREATURE);
            meta.setCustomModelData(GadgetKind.CREATURE_CATCHER.model(0));
            PaperItems.setLoreLine(meta, CreatureCatcherSettings.HOLDS_PREFIX, null);
        });
        prepare(stack);
        PaperItems.makeFresh(stack); // empty again, so it stacks with new ones
        player.getInventory().setItem(event.getHand(), stack);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.2f);
    }
}
