package io.github.odieusg.gadgetsatchel.item;

import io.github.odieusg.gadgetsatchel.GadgetSatchelRuntime;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.ParachuteSettings;
import io.github.odieusg.gadgetsatchel.parachute.Parachute;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Anvil, grindstone and crafting results for our items. Each item adds its own rules here;
 * our items never act as plain vanilla items in vanilla recipes.
 */
public final class Workstations {
    private Workstations() {
    }

    /** An anvil result with its level cost and how many of the right-hand item it uses. */
    public record AnvilResult(ItemStack result, int cost, int rightItemsUsed) {
    }

    /** A crafting rule an item adds: returns the result, ItemStack.EMPTY to refuse, or null to pass. */
    public interface CraftingRule {
        ItemStack craft(ItemStack vanillaResult, List<ItemStack> grid);
    }

    /** An anvil rule an item adds; null to pass. */
    public interface AnvilRule {
        AnvilResult combine(ItemStack left, ItemStack right);
    }

    private static final List<CraftingRule> CRAFTING = new ArrayList<>();
    private static final List<AnvilRule> ANVIL = new ArrayList<>();

    public static void addCraftingRule(CraftingRule rule) {
        CRAFTING.add(rule);
    }

    public static void addAnvilRule(AnvilRule rule) {
        ANVIL.add(rule);
    }

    /**
     * Our anvil result, ItemStack.EMPTY result to block vanilla, or null to leave vanilla's
     * result alone.
     */
    public static AnvilResult anvil(ItemStack left, ItemStack right) {
        if (GadgetSatchelRuntime.config() == null) {
            return null;
        }
        ParachuteSettings parachute = new ParachuteSettings(GadgetSatchelRuntime.config());
        ItemStack fitted = Parachute.anvil(left, right, parachute);
        if (fitted != null) {
            return new AnvilResult(fitted, parachute.anvilCost(), 1);
        }
        for (AnvilRule rule : ANVIL) {
            AnvilResult result = rule.combine(left, right);
            if (result != null) {
                return result;
            }
        }
        if (right.isEmpty()) {
            return null; // renaming is fine
        }
        GadgetKind leftKind = GadgetItems.kind(left);
        GadgetKind rightKind = GadgetItems.kind(right);
        boolean bothHooks = leftKind == GadgetKind.GRAPPLING_HOOK && rightKind == GadgetKind.GRAPPLING_HOOK;
        if ((leftKind != null || rightKind != null) && !bothHooks) {
            return new AnvilResult(ItemStack.EMPTY, 0, 0);
        }
        return null;
    }

    /** Our grindstone result, or null for vanilla's. */
    public static ItemStack grindstone(ItemStack top, ItemStack bottom) {
        if (GadgetSatchelRuntime.config() == null) {
            return null;
        }
        ItemStack plain = Parachute.grindstone(top, bottom, new ParachuteSettings(GadgetSatchelRuntime.config()));
        if (plain != null) {
            GadgetItems.edit(plain, tag -> tag.putBoolean(Parachute.RETURN_MARKER, true));
            return plain;
        }
        if (GadgetItems.kind(top) != null || GadgetItems.kind(bottom) != null) {
            return ItemStack.EMPTY;
        }
        return null;
    }

    /** The crafting result to show for {@code grid}, given vanilla's {@code result}. */
    public static ItemStack crafting(ItemStack result, List<ItemStack> grid) {
        if (GadgetSatchelRuntime.config() == null) {
            return result;
        }
        for (CraftingRule rule : CRAFTING) {
            ItemStack ours = rule.craft(result, grid);
            if (ours != null) {
                return ours;
            }
        }
        boolean recipeOfOurs = GadgetItems.data(result) != null;
        boolean ingredientOfOurs = grid.stream().anyMatch(stack -> GadgetItems.data(stack) != null);
        if (recipeOfOurs || ingredientOfOurs) {
            // One of our recipe outputs with no rule (item turned off), or our item used in a
            // vanilla recipe (like a parachute in a book).
            return ItemStack.EMPTY;
        }
        return result;
    }
}
