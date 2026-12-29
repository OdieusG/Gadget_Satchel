package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.FireballShieldSettings;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.SmallFireball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.util.Vector;

import java.util.UUID;

/** The fireball deflector on Paper. Same rules as the mod: see FireballShield in the shared code. */
final class PaperFireballShield implements Listener {
    static final NamespacedKey FITTED = PaperItems.key("deflector");
    private static final String REFLECTED_BY = GadgetSatchel.MOD_ID + ".reflected_by.";

    private final ConfigManager config;

    PaperFireballShield(ConfigManager config) {
        this.config = config;
    }

    ItemStack craft(String recipe, ItemStack[] matrix) {
        if (!recipe.equals("fireball_deflector")) {
            return null;
        }
        FireballShieldSettings settings = new FireballShieldSettings(config);
        return settings.enabled() && settings.recipe() ? PaperItems.create(GadgetKind.FIREBALL_DEFLECTOR, 0) : new ItemStack(Material.AIR);
    }

    PaperWorkstations.AnvilResult anvil(ItemStack left, ItemStack right) {
        FireballShieldSettings settings = new FireballShieldSettings(config);
        if (!settings.enabled() || !PaperItems.is(right, GadgetKind.FIREBALL_DEFLECTOR) || left == null
                || left.getType() != Material.SHIELD || PaperItems.kind(left) != null || has(left)) {
            return null;
        }
        ItemStack result = left.clone();
        result.setAmount(1);
        PaperItems.edit(result, meta -> {
            meta.getPersistentDataContainer().set(FITTED, PersistentDataType.INTEGER, 1);
            Component name = meta.hasItemName() ? meta.itemName() : Component.translatable(left.translationKey());
            meta.itemName(name.append(Component.text(FireballShieldSettings.NAME_SUFFIX)));
            PaperItems.setLoreLine(meta, FireballShieldSettings.LINE_PREFIX, PaperItems.line(FireballShieldSettings.LINE));
        });
        return new PaperWorkstations.AnvilResult(result, settings.anvilCost(), 1);
    }

    static boolean has(ItemStack stack) {
        return PaperItems.getInt(stack, FITTED, 0) > 0;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof SmallFireball fireball) || event.getHitEntity() == null) {
            return;
        }
        FireballShieldSettings settings = new FireballShieldSettings(config);
        Entity target = event.getHitEntity();
        UUID reflector = reflectedBy(fireball);
        if (reflector != null) {
            if (target.getUniqueId().equals(reflector)) {
                event.setCancelled(true);
                return;
            }
            if (target instanceof LivingEntity living) {
                event.setCancelled(true);
                Player player = Bukkit.getPlayer(reflector);
                double damage = settings.reflectedDamage();
                if (damage > 0) {
                    if (player != null) {
                        living.damage(damage, player);
                    } else {
                        living.damage(damage);
                    }
                    living.setFireTicks(Math.max(living.getFireTicks(), 100));
                }
                fireball.remove();
            }
            return;
        }
        if (!settings.enabled() || !(target instanceof Player player) || !player.isBlocking()) {
            return;
        }
        ItemStack shield = player.getActiveItem();
        if (!has(shield) || !inFront(player, fireball)) {
            return;
        }
        event.setCancelled(true);
        Vector motion = fireball.getVelocity();
        double speed = Math.max(motion.length(), 0.5);
        ProjectileSource shooter = fireball.getShooter();
        Vector direction;
        if (shooter instanceof LivingEntity owner && !owner.isDead() && owner.getWorld().equals(fireball.getWorld())) {
            direction = owner.getBoundingBox().getCenter().subtract(fireball.getLocation().toVector()).normalize();
        } else {
            direction = motion.lengthSquared() > 1.0E-6 ? motion.clone().normalize().multiply(-1) : player.getLocation().getDirection();
        }
        Vector velocity = direction.multiply(speed);
        fireball.setVelocity(velocity);
        fireball.setDirection(velocity);
        fireball.addScoreboardTag(REFLECTED_BY + player.getUniqueId());
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_SHIELD_BLOCK, 1.0f, 1.2f);
        damageShield(player, shield, settings.shieldDamagePerDeflect());
    }

    private static UUID reflectedBy(Projectile fireball) {
        for (String tag : fireball.getScoreboardTags()) {
            if (tag.startsWith(REFLECTED_BY)) {
                try {
                    return UUID.fromString(tag.substring(REFLECTED_BY.length()));
                } catch (IllegalArgumentException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static boolean inFront(Player player, Entity fireball) {
        Vector look = player.getLocation().getDirection();
        Vector to = fireball.getLocation().toVector().subtract(player.getLocation().toVector());
        return look.getX() * to.getX() + look.getZ() * to.getZ() > 0;
    }

    private static void damageShield(Player player, ItemStack shield, int amount) {
        if (amount <= 0 || player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        boolean mainHand = player.getInventory().getItemInMainHand().equals(shield);
        ItemStack copy = shield.clone();
        boolean broken = false;
        if (copy.getItemMeta() instanceof Damageable damageable) {
            int damage = damageable.getDamage() + amount;
            if (damage >= copy.getType().getMaxDurability()) {
                broken = true;
            } else {
                PaperItems.edit(copy, meta -> ((Damageable) meta).setDamage(damage));
            }
        }
        if (broken) {
            player.getWorld().playSound(player.getLocation(), Sound.ITEM_SHIELD_BREAK, 0.8f, 1.0f);
            copy = null;
        }
        if (mainHand) {
            player.getInventory().setItemInMainHand(copy);
        } else {
            player.getInventory().setItemInOffHand(copy);
        }
    }
}
