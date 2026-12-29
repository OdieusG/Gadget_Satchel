package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.PetUnitSettings;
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

/** The pet containment unit on Paper. Same rules as the mod: see PetUnit in the shared code. */
final class PaperPetUnit implements Listener {
    static final NamespacedKey PET = PaperItems.key("pet");
    static final NamespacedKey OWNER = PaperItems.key("pet_owner");

    private final ConfigManager config;

    PaperPetUnit(ConfigManager config) {
        this.config = config;
    }

    ItemStack craft(String recipe, ItemStack[] matrix) {
        if (!recipe.equals("pet_containment_unit")) {
            return null;
        }
        PetUnitSettings settings = new PetUnitSettings(config);
        return settings.enabled() && settings.recipe() ? prepare(PaperItems.create(GadgetKind.PET_UNIT, 0)) : new ItemStack(Material.AIR);
    }

    static ItemStack prepare(ItemStack stack) {
        PaperItems.edit(stack, meta -> PaperItems.setLoreLine(meta, "Empty", PaperItems.line(PetUnitSettings.EMPTY_LINE)));
        return stack;
    }

    private static String pet(ItemStack stack) {
        return stack.hasItemMeta() ? stack.getItemMeta().getPersistentDataContainer().get(PET, PersistentDataType.STRING) : null;
    }

    private static boolean hasOwner(Entity entity) {
        if (entity instanceof Tameable tameable) {
            return tameable.isTamed();
        }
        return entity instanceof Fox fox && (fox.getFirstTrustedPlayer() != null || fox.getSecondTrustedPlayer() != null);
    }

    private static boolean ownedBy(Entity entity, UUID player) {
        if (entity instanceof Tameable tameable && tameable.isTamed()) {
            AnimalTamer owner = tameable.getOwner();
            return owner != null && player.equals(owner.getUniqueId());
        }
        if (entity instanceof Fox fox) {
            AnimalTamer first = fox.getFirstTrustedPlayer();
            AnimalTamer second = fox.getSecondTrustedPlayer();
            return first != null && player.equals(first.getUniqueId()) || second != null && player.equals(second.getUniqueId());
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        EquipmentSlot hand = event.getHand();
        ItemStack stack = player.getInventory().getItem(hand);
        if (!PaperItems.is(stack, GadgetKind.PET_UNIT)) {
            return;
        }
        event.setCancelled(true);
        PetUnitSettings settings = new PetUnitSettings(config);
        if (!settings.enabled()) {
            return;
        }
        if (pet(stack) != null) {
            player.sendActionBar(Component.text("This unit already holds a pet"));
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
        boolean pet = hasOwner(target);
        if (pet && !ownedBy(target, player.getUniqueId())) {
            player.sendActionBar(Component.text("Only its owner can put a tamed pet in the unit"));
            return;
        }
        if (!pet && !settings.isLivestock(target.getType().getKey().toString())) {
            player.sendActionBar(Component.text("Only tamed pets and farm animals fit in the unit"));
            return;
        }
        if (living.isLeashed()) {
            player.sendActionBar(Component.text("Take its lead off first"));
            return;
        }
        org.bukkit.entity.EntitySnapshot snapshot = target.createSnapshot();
        if (snapshot == null) {
            player.sendActionBar(Component.text("Only a pet you tamed fits in the unit"));
            return;
        }
        String saved = snapshot.getAsString();
        Component name = target.name();
        target.remove();
        PaperItems.useOne(player, hand, stack); // a full unit is its own item
        PaperItems.edit(stack, meta -> {
            meta.getPersistentDataContainer().set(PET, PersistentDataType.STRING, saved);
            meta.getPersistentDataContainer().set(OWNER, PersistentDataType.STRING, pet ? player.getUniqueId().toString() : "");
            meta.setCustomModelData(GadgetKind.PET_UNIT_FULL_MODEL);
            PaperItems.setLoreLine(meta, "Empty", null);
            PaperItems.setLoreLine(meta, PetUnitSettings.HOLDS_PREFIX, Component.text(PetUnitSettings.HOLDS_PREFIX, NamedTextColor.GRAY)
                    .append(name).decoration(TextDecoration.ITALIC, false));
        });
        player.getInventory().setItem(hand, stack);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.4f);
        player.sendActionBar(Component.empty().append(name).append(Component.text(" is safe in the unit")));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlock(PlayerInteractEvent event) {
        ItemStack stack = event.getItem();
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || event.getHand() == null
                || !PaperItems.is(stack, GadgetKind.PET_UNIT)) {
            return;
        }
        String saved = pet(stack);
        PetUnitSettings settings = new PetUnitSettings(config);
        if (saved == null || !settings.enabled()) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        String owner = stack.getItemMeta().getPersistentDataContainer().get(OWNER, PersistentDataType.STRING);
        if (settings.ownerOnly() && owner != null && !owner.isEmpty() && !player.getUniqueId().toString().equals(owner)) {
            player.sendActionBar(Component.text("Only the pet's owner can let it out"));
            return;
        }
        Block at = block.getRelative(event.getBlockFace());
        Location where = at.getLocation().add(0.5, 0, 0.5);
        where.setYaw(player.getLocation().getYaw() + 180.0f);
        Entity pet;
        try {
            pet = Bukkit.getEntityFactory().createEntitySnapshot(saved).createEntity(where);
        } catch (RuntimeException exception) {
            pet = null;
        }
        if (pet == null || !pet.isValid() && !pet.spawnAt(where)) {
            player.sendActionBar(Component.text("The pet couldn't be let out"));
            return;
        }
        pet.setFallDistance(0);
        PaperItems.edit(stack, meta -> {
            meta.getPersistentDataContainer().remove(PET);
            meta.getPersistentDataContainer().remove(OWNER);
            meta.setCustomModelData(GadgetKind.PET_UNIT.model(0));
            PaperItems.setLoreLine(meta, PetUnitSettings.HOLDS_PREFIX, null);
        });
        prepare(stack);
        PaperItems.makeFresh(stack); // empty again, so it stacks with new ones
        player.getInventory().setItem(event.getHand(), stack);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.0f);
    }
}
