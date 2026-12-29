package io.github.odieusg.gadgetsatchel.item;

import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import io.github.odieusg.gadgetsatchel.core.RecipeBook;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    /** Shows the player our recipes in their recipe book, or takes out the ones that are turned off. */
    public static void updateBook(ServerPlayer player, ConfigManager config) {
        List<String> shown = new ArrayList<>();
        List<String> hidden = new ArrayList<>();
        for (Map.Entry<String, Boolean> entry : RecipeBook.entries(config).entrySet()) {
            (entry.getValue() ? shown : hidden).add(GadgetSatchel.MOD_ID + ":" + entry.getKey());
        }
        Compat.setRecipesKnown(player, shown, true);
        Compat.setRecipesKnown(player, hidden, false);
    }
}
