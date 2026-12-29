package io.github.odieusg.gadgetsatchel.pet;

import io.github.odieusg.gadgetsatchel.GadgetSatchelRuntime;
import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.CreatureCatcherSettings;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.item.GadgetItems;
import io.github.odieusg.gadgetsatchel.item.Recipes;
import io.github.odieusg.gadgetsatchel.item.Workstations;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The creature catcher: holds one villager or mob (saved whole, so a villager keeps its job,
 * level and trades) for building trading halls and farms. Anyone holding it can let it out.
 * Bosses never go in, and neither does someone else's tamed pet.
 */
public final class CreatureCatcher {
    private static final String CREATURE = "creature";

    private CreatureCatcher() {
    }

    public static void register() {
        Workstations.addCraftingRule((result, grid) -> {
            if (!"creature_catcher".equals(Recipes.marker(result))) {
                return null;
            }
            CreatureCatcherSettings settings = new CreatureCatcherSettings(GadgetSatchelRuntime.config());
            return settings.enabled() && settings.recipe() ? prepare(GadgetItems.create(GadgetKind.CREATURE_CATCHER, 0)) : ItemStack.EMPTY;
        });
    }

    public static ItemStack prepare(ItemStack stack) {
        GadgetItems.setLoreLine(stack, "Empty", GadgetItems.line(CreatureCatcherSettings.EMPTY_LINE));
        return stack;
    }

    private static CompoundTag creature(ItemStack stack) {
        CompoundTag data = GadgetItems.data(stack);
        return data == null ? null : Compat.getCompound(data, CREATURE);
    }

    /** Right-click on a mob. True when we handled it. */
    public static boolean interact(ServerPlayer player, Entity target, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ConfigManager config = GadgetSatchelRuntime.config();
        if (config == null || !GadgetItems.is(stack, GadgetKind.CREATURE_CATCHER)) {
            return false;
        }
        CreatureCatcherSettings settings = new CreatureCatcherSettings(config);
        if (!settings.enabled()) {
            return true;
        }
        if (creature(stack) != null) {
            Compat.actionBar(player, Component.literal("This catcher already holds a creature"));
            return true;
        }
        if (!(target instanceof LivingEntity) || target instanceof Player || !target.isAlive()) {
            return false;
        }
        if (target.isPassenger() || target.isVehicle()) {
            Compat.actionBar(player, Component.literal("It can't go in while something is riding it"));
            return true;
        }
        CompoundTag saved = Compat.saveEntity(target);
        if (saved == null) {
            return true;
        }
        if (!settings.canCatch(Compat.getString(saved, "id", ""))) {
            Compat.actionBar(player, Component.literal("The catcher can't hold that one"));
            return true;
        }
        if (PetUnit.hasOwner(saved) && !PetUnit.ownedBy(saved, player.getUUID())) {
            Compat.actionBar(player, Component.literal("That's someone else's pet"));
            return true;
        }
        if (saved.contains("leash")) {
            Compat.actionBar(player, Component.literal("Take its lead off first"));
            return true;
        }
        Component name = target.getName();
        target.discard();
        GadgetItems.useOne(player, stack); // a full catcher is its own item
        GadgetItems.edit(stack, tag -> tag.put(CREATURE, saved));
        Compat.setModel(stack, GadgetKind.CATCHER_FULL_MODEL);
        GadgetItems.setLoreLine(stack, "Empty", null);
        GadgetItems.setLoreLine(stack, CreatureCatcherSettings.HOLDS_PREFIX, Component.literal(CreatureCatcherSettings.HOLDS_PREFIX)
                .append(name).withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY)));
        Compat.playSound(player, "minecraft:entity.enderman.teleport", 0.8f, 1.6f);
        Compat.actionBar(player, Component.literal("Caught ").append(name));
        return true;
    }

    /** Right-click on a block with a full catcher: lets the creature out on that side of the block. */
    public static boolean release(ServerPlayer player, ItemStack stack, BlockHitResult hit, ConfigManager config) {
        CompoundTag saved = creature(stack);
        if (saved == null || !new CreatureCatcherSettings(config).enabled()) {
            return saved != null;
        }
        ServerLevel level = Compat.serverLevel(player);
        BlockPos at = hit.getBlockPos().relative(hit.getDirection());
        Entity creature = Compat.loadEntity(level, saved, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, player.getYRot() + 180.0f);
        if (creature == null) {
            Compat.actionBar(player, Component.literal("The creature couldn't be let out"));
            return true;
        }
        creature.fallDistance = 0;
        creature.setDeltaMovement(0, 0, 0);
        if (!level.tryAddFreshEntityWithPassengers(creature)) {
            Compat.actionBar(player, Component.literal("That creature is already out somewhere else"));
            return true;
        }
        GadgetItems.remove(stack, CREATURE);
        GadgetItems.edit(stack, tag -> tag.putString("item", GadgetKind.CREATURE_CATCHER.id()));
        Compat.setModel(stack, GadgetKind.CREATURE_CATCHER.model(0));
        GadgetItems.setLoreLine(stack, CreatureCatcherSettings.HOLDS_PREFIX, null);
        prepare(stack);
        GadgetItems.makeFresh(stack); // empty again, so it stacks with new ones
        Compat.playSound(player, "minecraft:entity.enderman.teleport", 0.8f, 1.2f);
        return true;
    }
}
