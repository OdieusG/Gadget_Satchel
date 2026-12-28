package io.github.odieusg.gadgetsatchel.item;

import io.github.odieusg.gadgetsatchel.compat.Compat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * Our crafting recipes are data-pack recipes whose result is the base item with a marker
 * ("recipe": "<name>") in our custom data. The crafting rules swap that for the real item.
 */
public final class Recipes {
    private Recipes() {
    }

    /** The recipe marker on a vanilla crafting result, or null. */
    public static String marker(ItemStack result) {
        CompoundTag data = GadgetItems.data(result);
        if (data == null) {
            return null;
        }
        String recipe = Compat.getString(data, "recipe", "");
        return recipe.isEmpty() ? null : recipe;
    }
}
