package io.github.odieusg.gadgetsatchel.pet;

import io.github.odieusg.gadgetsatchel.GadgetSatchelRuntime;
import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.PetUnitSettings;
import io.github.odieusg.gadgetsatchel.item.GadgetItems;
import io.github.odieusg.gadgetsatchel.item.Recipes;
import io.github.odieusg.gadgetsatchel.item.Workstations;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;

import java.util.UUID;

/**
 * The pet containment unit: right-click your own tamed animal to put it in (saved whole: name,
 * health, owner, gear), right-click a block to let it out. One pet at a time, reusable.
 */
public final class PetUnit {
    private static final String PET = "pet";
    private static final String OWNER = "pet_owner";

    private PetUnit() {
    }

    public static void register() {
        Workstations.addCraftingRule((result, grid) -> {
            if (!"pet_containment_unit".equals(Recipes.marker(result))) {
                return null;
            }
            PetUnitSettings settings = new PetUnitSettings(GadgetSatchelRuntime.config());
            return settings.enabled() && settings.recipe() ? prepare(GadgetItems.create(GadgetKind.PET_UNIT, 0)) : ItemStack.EMPTY;
        });
    }

    public static ItemStack prepare(ItemStack stack) {
        GadgetItems.setLoreLine(stack, "Empty", GadgetItems.line(PetUnitSettings.EMPTY_LINE));
        return stack;
    }

    private static CompoundTag pet(ItemStack stack) {
        CompoundTag data = GadgetItems.data(stack);
        return data == null ? null : Compat.getCompound(data, PET);
    }

    /** True when the saved animal has an owner (or, for a fox, trusts someone). */
    static boolean hasOwner(CompoundTag saved) {
        if (uuid(saved.get("Owner")) != null) {
            return true;
        }
        if (saved.get("Trusted") instanceof ListTag trusted) {
            for (Tag entry : trusted) {
                if (uuid(entry) != null) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The owner (or a fox's trusted player) in saved entity data. */
    static boolean ownedBy(CompoundTag saved, UUID player) {
        if (player.equals(uuid(saved.get("Owner")))) {
            return true;
        }
        if (saved.get("Trusted") instanceof ListTag trusted) {
            for (Tag entry : trusted) {
                if (player.equals(uuid(entry))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static UUID uuid(Tag tag) {
        if (tag instanceof IntArrayTag array && array.getAsIntArray().length == 4) {
            return UUIDUtil.uuidFromIntArray(array.getAsIntArray());
        }
        return null;
    }

    /** Right-click on a mob. True when we handled it. */
    public static boolean interact(ServerPlayer player, Entity target, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ConfigManager config = GadgetSatchelRuntime.config();
        if (config == null || !GadgetItems.is(stack, GadgetKind.PET_UNIT)) {
            return false;
        }
        PetUnitSettings settings = new PetUnitSettings(config);
        if (!settings.enabled()) {
            return true;
        }
        if (pet(stack) != null) {
            Compat.actionBar(player, Component.literal("This unit already holds a pet"));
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
        // A tamed pet goes in only for its owner, and only its owner lets it out. An untamed farm
        // animal on the livestock list goes in for anyone, and anyone can let it out.
        boolean pet = hasOwner(saved);
        if (pet && !ownedBy(saved, player.getUUID())) {
            Compat.actionBar(player, Component.literal("Only its owner can put a tamed pet in the unit"));
            return true;
        }
        if (!pet && !settings.isLivestock(Compat.getString(saved, "id", ""))) {
            Compat.actionBar(player, Component.literal("Only tamed pets and farm animals fit in the unit"));
            return true;
        }
        if (saved.contains("leash")) {
            Compat.actionBar(player, Component.literal("Take its lead off first"));
            return true;
        }
        Component name = target.getName();
        target.discard();
        GadgetItems.useOne(player, stack); // a full unit is its own item
        GadgetItems.edit(stack, tag -> {
            tag.put(PET, saved);
            tag.putString(OWNER, pet ? player.getUUID().toString() : "");
        });
        Compat.setModel(stack, GadgetKind.PET_UNIT_FULL_MODEL);
        GadgetItems.setLoreLine(stack, "Empty", null);
        GadgetItems.setLoreLine(stack, PetUnitSettings.HOLDS_PREFIX, Component.literal(PetUnitSettings.HOLDS_PREFIX)
                .append(name).withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY)));
        Compat.playSound(player, "minecraft:entity.enderman.teleport", 0.8f, 1.4f);
        Compat.actionBar(player, Component.literal("").append(name).append(" is safe in the unit"));
        return true;
    }

    /** Right-click on a block with a full unit: lets the pet out on that side of the block. */
    public static boolean release(ServerPlayer player, ItemStack stack, BlockHitResult hit, ConfigManager config) {
        CompoundTag saved = pet(stack);
        PetUnitSettings settings = new PetUnitSettings(config);
        if (saved == null || !settings.enabled()) {
            return saved != null;
        }
        CompoundTag data = GadgetItems.data(stack);
        String owner = data == null ? "" : Compat.getString(data, OWNER, "");
        if (settings.ownerOnly() && !owner.isEmpty() && !player.getUUID().toString().equals(owner)) {
            Compat.actionBar(player, Component.literal("Only the pet's owner can let it out"));
            return true;
        }
        ServerLevel level = Compat.serverLevel(player);
        BlockPos at = hit.getBlockPos().relative(hit.getDirection());
        Entity pet = Compat.loadEntity(level, saved, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, player.getYRot() + 180.0f);
        if (pet == null) {
            Compat.actionBar(player, Component.literal("The pet couldn't be let out"));
            return true;
        }
        pet.fallDistance = 0;
        pet.setDeltaMovement(0, 0, 0);
        if (!level.tryAddFreshEntityWithPassengers(pet)) {
            Compat.actionBar(player, Component.literal("The pet is already out somewhere else"));
            return true;
        }
        GadgetItems.remove(stack, PET, OWNER);
        GadgetItems.edit(stack, tag -> tag.putString("item", GadgetKind.PET_UNIT.id()));
        Compat.setModel(stack, GadgetKind.PET_UNIT.model(0));
        GadgetItems.setLoreLine(stack, PetUnitSettings.HOLDS_PREFIX, null);
        prepare(stack);
        GadgetItems.makeFresh(stack); // empty again, so it stacks with new ones
        Compat.playSound(player, "minecraft:entity.enderman.teleport", 0.8f, 1.0f);
        return true;
    }
}
