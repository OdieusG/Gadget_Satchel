package io.github.odieusg.gadgetsatchel.paper;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;

import java.util.Map;

/**
 * Our crafting recipes on Paper. The result shown in the recipe book is a preview; the real
 * item is built when the grid is filled (PaperWorkstations), so config changes apply at once.
 */
final class PaperRecipes {
    private PaperRecipes() {
    }

    static void shaped(String name, ItemStack preview, String[] pattern, Map<Character, Material> key) {
        NamespacedKey id = PaperItems.key(name);
        Bukkit.removeRecipe(id);
        ShapedRecipe recipe = new ShapedRecipe(id, preview);
        recipe.shape(pattern);
        key.forEach(recipe::setIngredient);
        Bukkit.addRecipe(recipe);
    }

    static void shapeless(String name, ItemStack preview, Map<Material, Integer> ingredients) {
        NamespacedKey id = PaperItems.key(name);
        Bukkit.removeRecipe(id);
        ShapelessRecipe recipe = new ShapelessRecipe(id, preview);
        ingredients.forEach((material, count) -> recipe.addIngredient(count, material));
        Bukkit.addRecipe(recipe);
    }
}
