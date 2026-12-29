package io.github.odieusg.gadgetsatchel.shield;

import io.github.odieusg.gadgetsatchel.GadgetSatchelRuntime;
import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.FireballShieldSettings;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import io.github.odieusg.gadgetsatchel.item.GadgetItems;
import io.github.odieusg.gadgetsatchel.item.Recipes;
import io.github.odieusg.gadgetsatchel.item.Workstations;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * The fireball deflector: a plate fitted to a shield in an anvil. Blocking a small fireball (a
 * blaze's, or a fire charge) with it sends the fireball back at whoever threw it; a sent-back
 * fireball does plain damage, so it hurts blazes too.
 */
public final class FireballShield {
    private static final String FITTED = "deflector";
    /** Entity tag on a sent-back fireball, followed by the UUID of the player who sent it. */
    private static final String REFLECTED_BY = GadgetSatchel.MOD_ID + ".reflected_by.";

    private FireballShield() {
    }

    public static void register() {
        Workstations.addCraftingRule((result, grid) -> {
            if (!"fireball_deflector".equals(Recipes.marker(result))) {
                return null;
            }
            FireballShieldSettings settings = new FireballShieldSettings(GadgetSatchelRuntime.config());
            return settings.enabled() && settings.recipe() ? GadgetItems.create(GadgetKind.FIREBALL_DEFLECTOR, 0) : ItemStack.EMPTY;
        });
        Workstations.addAnvilRule((left, right) -> {
            FireballShieldSettings settings = new FireballShieldSettings(GadgetSatchelRuntime.config());
            if (!settings.enabled() || !GadgetItems.is(right, GadgetKind.FIREBALL_DEFLECTOR) || !isShield(left) || has(left)) {
                return null;
            }
            return new Workstations.AnvilResult(fit(left), settings.anvilCost(), 1);
        });
    }

    static boolean isShield(ItemStack stack) {
        return !stack.isEmpty() && GadgetItems.kind(stack) == null && Compat.itemId(stack.getItem()).equals("minecraft:shield");
    }

    public static boolean has(ItemStack stack) {
        CompoundTag data = GadgetItems.data(stack);
        return data != null && Compat.getInt(data, FITTED, 0) > 0;
    }

    static ItemStack fit(ItemStack shield) {
        ItemStack result = shield.copy();
        result.setCount(1);
        Component name = shield.getHoverName();
        GadgetItems.edit(result, tag -> tag.putInt(FITTED, 1));
        result.set(DataComponents.ITEM_NAME, Component.empty().append(name).append(FireballShieldSettings.NAME_SUFFIX));
        GadgetItems.setLoreLine(result, FireballShieldSettings.LINE_PREFIX, GadgetItems.line(FireballShieldSettings.LINE));
        return result;
    }

    /** A small fireball is about to hit something. True when we handled it (vanilla's hit is skipped). */
    public static boolean onHit(Projectile fireball, HitResult hit) {
        ConfigManager config = GadgetSatchelRuntime.config();
        if (config == null || !(hit instanceof EntityHitResult entityHit) || !(fireball.level() instanceof ServerLevel level)) {
            return false;
        }
        FireballShieldSettings settings = new FireballShieldSettings(config);
        Entity target = entityHit.getEntity();
        UUID reflector = reflectedBy(fireball);
        if (reflector != null) {
            if (target.getUUID().equals(reflector)) {
                return true; // flies on through the player who sent it back
            }
            if (target instanceof LivingEntity) {
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(reflector);
                float damage = (float) settings.reflectedDamage();
                if (damage > 0) {
                    if (player != null) {
                        Compat.hurtByPlayer(target, player, damage);
                    }
                    target.igniteForSeconds(5.0f);
                }
                fireball.discard();
                return true;
            }
            return false;
        }
        if (!settings.enabled() || !(target instanceof ServerPlayer player) || !player.isBlocking()) {
            return false;
        }
        ItemStack shield = player.getUseItem();
        if (!has(shield) || !inFront(player, fireball)) {
            return false;
        }
        Vec3 motion = fireball.getDeltaMovement();
        double speed = Math.max(motion.length(), 0.5);
        Entity owner = fireball.getOwner();
        Vec3 direction;
        if (owner instanceof LivingEntity && owner.isAlive() && owner.level() == fireball.level()) {
            direction = owner.getBoundingBox().getCenter().subtract(fireball.position()).normalize();
        } else {
            direction = motion.lengthSqr() > 1.0E-6 ? motion.normalize().scale(-1) : player.getLookAngle();
        }
        Compat.setVelocity(fireball, direction.x * speed, direction.y * speed, direction.z * speed);
        fireball.addTag(REFLECTED_BY + player.getUUID());
        Compat.playSound(player, "minecraft:item.shield.block", 1.0f, 1.2f);
        damageShield(player, shield, settings.shieldDamagePerDeflect());
        return true;
    }

    private static UUID reflectedBy(Entity fireball) {
        for (String tag : Compat.tags(fireball)) {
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

    /** The fireball comes from where the player is looking (within 90 degrees either side), like a shield block. */
    private static boolean inFront(ServerPlayer player, Entity fireball) {
        Vec3 look = player.getLookAngle();
        Vec3 toFireball = fireball.position().subtract(player.position());
        return look.x * toFireball.x + look.z * toFireball.z > 0;
    }

    private static void damageShield(ServerPlayer player, ItemStack shield, int amount) {
        if (amount <= 0 || player.getAbilities().instabuild || !shield.isDamageableItem()) {
            return;
        }
        int damage = shield.getDamageValue() + amount;
        if (damage >= shield.getMaxDamage()) {
            Compat.playSound(player, "minecraft:item.shield.break", 0.8f, 0.8f + player.getRandom().nextFloat() * 0.4f);
            shield.shrink(1);
        } else {
            shield.setDamageValue(damage);
        }
    }
}
