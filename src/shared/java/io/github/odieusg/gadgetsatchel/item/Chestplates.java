package io.github.odieusg.gadgetsatchel.item;

import io.github.odieusg.gadgetsatchel.GadgetSatchelRuntime;
import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.JetpackRules;
import io.github.odieusg.gadgetsatchel.core.JetpackSettings;
import io.github.odieusg.gadgetsatchel.core.ParachuteSettings;
import io.github.odieusg.gadgetsatchel.jetpack.Jetpack;
import io.github.odieusg.gadgetsatchel.parachute.Parachute;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Chestplates carrying a parachute, a jetpack or both: their name, and taking gadgets off again. */
public final class Chestplates {
    private Chestplates() {
    }

    /** Names the chestplate after what's fitted, e.g. "Iron Chestplate with Jetpack and Parachute". */
    public static void rename(ItemStack stack) {
        String suffix = JetpackRules.chestplateSuffix(Jetpack.has(stack), Parachute.uses(stack) > 0);
        ItemStack fresh = new ItemStack(stack.getItem());
        if (suffix.isEmpty()) {
            Component freshName = fresh.get(DataComponents.ITEM_NAME);
            if (freshName == null) {
                stack.remove(DataComponents.ITEM_NAME);
            } else {
                stack.set(DataComponents.ITEM_NAME, freshName);
            }
            return;
        }
        stack.set(DataComponents.ITEM_NAME, Component.empty().append(fresh.getHoverName()).append(suffix));
    }

    /** Grindstone result for a chestplate with gadgets the config lets a grindstone take off, or null. */
    public static ItemStack grindstone(ItemStack top, ItemStack bottom) {
        ItemStack only = top.isEmpty() ? bottom : bottom.isEmpty() ? top : ItemStack.EMPTY;
        if (only.isEmpty()) {
            return null;
        }
        boolean parachute = new ParachuteSettings(GadgetSatchelRuntime.config()).grindstoneRemoval()
                && Parachute.uses(only) > 0;
        boolean jetpack = new JetpackSettings(GadgetSatchelRuntime.config()).grindstoneRemoval() && Jetpack.has(only);
        if (!parachute && !jetpack) {
            return null;
        }
        ItemStack plain = only.copy();
        if (parachute) {
            Parachute.setUses(plain, 0);
            GadgetItems.edit(plain, tag -> tag.putBoolean(Parachute.RETURN_MARKER, true));
        }
        if (jetpack) {
            Jetpack.remove(plain);
            GadgetItems.edit(plain, tag -> tag.putBoolean(Jetpack.RETURN_MARKER, true));
        }
        return plain;
    }

    /** Gives back the gadgets taken off chestplates that just came out of a grindstone. */
    public static void returnGadgets(ServerPlayer player) {
        returnFrom(player, player.containerMenu.getCarried());
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            returnFrom(player, player.getInventory().getItem(slot));
        }
    }

    private static void returnFrom(ServerPlayer player, ItemStack stack) {
        CompoundTag data = GadgetItems.data(stack);
        if (data == null) {
            return;
        }
        if (data.contains(Parachute.RETURN_MARKER)) {
            GadgetItems.remove(stack, Parachute.RETURN_MARKER);
            give(player, GadgetItems.create(GadgetKind.PARACHUTE, 0));
        }
        if (data.contains(Jetpack.RETURN_MARKER)) {
            GadgetItems.remove(stack, Jetpack.RETURN_MARKER);
            give(player, GadgetItems.create(GadgetKind.JETPACK, 0));
        }
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            Compat.dropFrom(player, stack);
        }
    }
}
