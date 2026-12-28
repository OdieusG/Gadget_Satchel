package io.github.odieusg.gadgetsatchel.parachute;

import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import io.github.odieusg.gadgetsatchel.core.ParachuteRules;
import io.github.odieusg.gadgetsatchel.core.ParachuteSettings;
import io.github.odieusg.gadgetsatchel.item.GadgetItems;
import io.github.odieusg.gadgetsatchel.mixin.ServerGamePacketListenerImplAccessor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The parachute: fused onto a chestplate in an anvil, opens by itself after a long fall (or on
 * a jump mid-air), gives slow falling until the player lands or hits water.
 */
public final class Parachute {
    /** Entity tags (saved with the player) for each player's own auto-open choice. */
    public static final String TAG_AUTO_OFF = GadgetSatchel.MOD_ID + ".parachute_auto_off";
    public static final String TAG_AUTO_ON = GadgetSatchel.MOD_ID + ".parachute_auto_on";
    private static final String USES = "parachute_uses";
    /** Set on a chestplate a grindstone just took the parachute off; the parachute item is handed back. */
    public static final String RETURN_MARKER = "return_parachute";

    private static final Set<UUID> open = new HashSet<>();
    private static final Map<UUID, Boolean> keyWasDown = new HashMap<>();
    /** Where each falling player was last tick, to measure how fast they really fall. */
    private static final Map<UUID, double[]> lastPosition = new HashMap<>();

    private Parachute() {
    }

    // ---------- the chestplate ----------

    public static boolean isChestplate(ItemStack stack) {
        if (stack.isEmpty() || GadgetItems.kind(stack) != null) {
            return false;
        }
        String id = Compat.itemId(stack.getItem());
        return id.endsWith("_chestplate");
    }

    /** Parachute uses left on a chestplate, 0 when it has none. */
    public static int uses(ItemStack stack) {
        CompoundTag data = GadgetItems.data(stack);
        return data == null ? 0 : Compat.getInt(data, USES, 0);
    }

    /** A copy of {@code chestplate} with a parachute good for {@code uses} openings. */
    public static ItemStack fit(ItemStack chestplate, int uses) {
        ItemStack result = chestplate.copy();
        result.setCount(1);
        GadgetItems.edit(result, tag -> tag.putInt(USES, uses));
        ItemStack fresh = new ItemStack(chestplate.getItem());
        result.set(DataComponents.ITEM_NAME, Component.empty().append(fresh.getHoverName())
                .append(ParachuteSettings.NAME_SUFFIX));
        GadgetItems.setLoreLine(result, ParachuteSettings.USES_LINE_PREFIX,
                GadgetItems.line(ParachuteSettings.usesLine(uses)));
        return result;
    }

    /** Sets the uses left; 0 turns it back into a plain chestplate. */
    public static void setUses(ItemStack stack, int uses) {
        if (uses > 0) {
            GadgetItems.edit(stack, tag -> tag.putInt(USES, uses));
            GadgetItems.setLoreLine(stack, ParachuteSettings.USES_LINE_PREFIX,
                    GadgetItems.line(ParachuteSettings.usesLine(uses)));
            return;
        }
        GadgetItems.clear(stack);
        GadgetItems.setLoreLine(stack, ParachuteSettings.USES_LINE_PREFIX, null);
        Component freshName = new ItemStack(stack.getItem()).get(DataComponents.ITEM_NAME);
        if (freshName == null) {
            stack.remove(DataComponents.ITEM_NAME);
        } else {
            stack.set(DataComponents.ITEM_NAME, freshName);
        }
    }

    // ---------- anvil and grindstone ----------

    /** Anvil result for chestplate + parachute, or null when they don't combine. */
    public static ItemStack anvil(ItemStack left, ItemStack right, ParachuteSettings settings) {
        if (!settings.enabled() || !GadgetItems.is(right, GadgetKind.PARACHUTE) || right.getCount() < 1) {
            return null;
        }
        boolean hasParachute = uses(left) > 0;
        if (!hasParachute && !isChestplate(left)) {
            return null;
        }
        if (hasParachute && uses(left) >= settings.uses()) {
            return null;
        }
        return fit(left, settings.uses());
    }

    /** Grindstone result for a chestplate with a parachute: the plain chestplate. */
    public static ItemStack grindstone(ItemStack top, ItemStack bottom, ParachuteSettings settings) {
        if (!settings.grindstoneRemoval()) {
            return null;
        }
        ItemStack only = top.isEmpty() ? bottom : bottom.isEmpty() ? top : ItemStack.EMPTY;
        if (only.isEmpty() || uses(only) <= 0) {
            return null;
        }
        ItemStack plain = only.copy();
        setUses(plain, 0);
        return plain;
    }

    // ---------- the tick ----------

    public static boolean autoOpen(ServerPlayer player, ParachuteSettings settings) {
        if (Compat.tags(player).contains(TAG_AUTO_OFF)) {
            return false;
        }
        if (Compat.tags(player).contains(TAG_AUTO_ON)) {
            return true;
        }
        return settings.autoOpenDefault();
    }

    public static void setAutoOpen(ServerPlayer player, boolean on) {
        player.removeTag(on ? TAG_AUTO_OFF : TAG_AUTO_ON);
        player.addTag(on ? TAG_AUTO_ON : TAG_AUTO_OFF);
    }

    public static boolean isOpen(ServerPlayer player) {
        return open.contains(player.getUUID());
    }

    public static void tick(ServerPlayer player, ConfigManager config) {
        ParachuteSettings settings = new ParachuteSettings(config);
        UUID id = player.getUUID();
        boolean keyDown = Compat.parachuteKeyDown(player);
        boolean wasDown = keyWasDown.getOrDefault(id, keyDown);
        keyWasDown.put(id, keyDown);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        int uses = uses(chest);
        boolean isOpen = open.contains(id);
        if (!settings.enabled() || uses <= 0 || player.isSpectator() || !player.isAlive()) {
            if (isOpen) {
                open.remove(id);
            }
            lastPosition.remove(id);
            return;
        }
        boolean flying = player.getAbilities().flying || player.isFallFlying() || player.isPassenger()
                || player.onClimbable() || player.isSleeping();
        ParachuteRules.Situation now = new ParachuteRules.Situation(
                !player.onGround(), player.isInWater() || player.isInLava(), flying,
                (float) player.fallDistance, player.getDeltaMovement().y, keyDown, wasDown, autoOpen(player, settings));
        switch (ParachuteRules.decide(isOpen, now, settings)) {
            case OPEN_AUTO, OPEN_MANUAL -> {
                open.add(id);
                player.fallDistance = 0;
                Compat.playSound(player, "minecraft:block.wool.place", 1.0f, 0.7f);
                Compat.actionBar(player, Component.literal("Parachute open (" + uses
                        + (uses == 1 ? " use" : " uses") + " left)"));
                floating(player, settings);
            }
            case CLOSE -> {
                open.remove(id);
                int left = uses - 1;
                setUses(chest, left);
                Compat.actionBar(player, Component.literal(left > 0
                        ? "Parachute packed away (" + left + (left == 1 ? " use" : " uses") + " left)"
                        : "Your parachute is worn out"));
            }
            case NONE -> {
                if (isOpen) {
                    floating(player, settings);
                }
            }
        }
        if (!open.contains(id)) {
            lastPosition.remove(id);
        }
    }

    private static void floating(ServerPlayer player, ParachuteSettings settings) {
        player.fallDistance = 0;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10, 0, false, false, false));
        Vec3 motion = player.getDeltaMovement();
        double vx = motion.x;
        double vy = motion.y;
        double vz = motion.z;
        boolean push = false;
        double[] here = {player.getX(), player.getY(), player.getZ()};
        double[] last = lastPosition.put(player.getUUID(), here);
        double steer = settings.steeringSpeed();
        if (steer > 0 && Compat.forwardKeyDown(player)) {
            double[] next = ParachuteRules.steer(motion.x, motion.z, player.getYRot(), steer);
            vx = next[0];
            vz = next[1];
            push = true;
        }
        if (last != null && here[1] - last[1] < -0.02) {
            // A slow, steady descent can look like hovering to the server's "floating too long" check
            // (Forge kicks for it); the player really is coming down, so clear that counter.
            ((ServerGamePacketListenerImplAccessor) player.connection).gadgetsatchel$setAboveGroundTickCount(0);
        }
        if (last != null) {
            // The player's own client moves them, so measure the real fall from their position.
            double braked = ParachuteRules.brake(here[1] - last[1], settings.fallSpeed());
            if (!Double.isNaN(braked)) {
                if (!push) {
                    vx = here[0] - last[0];
                    vz = here[2] - last[2];
                }
                vy = braked;
                push = true;
            }
        }
        if (push) {
            Compat.setVelocity(player, vx, vy, vz);
        }
    }

    /** Gives back the parachute for chestplates that just came out of a grindstone. */
    public static void returnParachutes(ServerPlayer player) {
        ItemStack carried = player.containerMenu.getCarried();
        int found = clearMarker(carried);
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            found += clearMarker(player.getInventory().getItem(slot));
        }
        for (int i = 0; i < found; i++) {
            ItemStack parachute = GadgetItems.create(GadgetKind.PARACHUTE, 0);
            if (!player.getInventory().add(parachute)) {
                Compat.dropFrom(player, parachute);
            }
        }
    }

    private static int clearMarker(ItemStack stack) {
        CompoundTag data = GadgetItems.data(stack);
        if (data == null || !data.contains(RETURN_MARKER)) {
            return 0;
        }
        GadgetItems.clear(stack);
        return 1;
    }

    public static void forget(UUID player) {
        open.remove(player);
        lastPosition.remove(player);
        keyWasDown.remove(player);
    }
}
