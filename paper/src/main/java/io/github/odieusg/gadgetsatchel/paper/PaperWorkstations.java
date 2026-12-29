package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import io.github.odieusg.gadgetsatchel.core.ParachuteSettings;
import org.bukkit.Keyed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

import java.util.ArrayList;
import java.util.List;

/** Anvil, grindstone and crafting results for our items on Paper. */
final class PaperWorkstations implements Listener {
    record AnvilResult(ItemStack result, int cost, int rightItemsUsed) {
    }

    interface AnvilRule {
        AnvilResult combine(ItemStack left, ItemStack right);
    }

    /** Builds the crafting result for one of our recipes (by recipe name); null refuses it. */
    interface CraftingRule {
        ItemStack craft(String recipe, ItemStack[] matrix);
    }

    private final ConfigManager config;
    private final PaperParachute parachute;
    private final List<AnvilRule> anvilRules = new ArrayList<>();
    private final List<CraftingRule> craftingRules = new ArrayList<>();

    PaperWorkstations(ConfigManager config, PaperParachute parachute) {
        this.config = config;
        this.parachute = parachute;
    }

    void addAnvilRule(AnvilRule rule) {
        anvilRules.add(rule);
    }

    void addCraftingRule(CraftingRule rule) {
        craftingRules.add(rule);
    }

    @EventHandler(priority = EventPriority.HIGH)
    @SuppressWarnings("deprecation")
    public void onAnvil(PrepareAnvilEvent event) {
        AnvilInventory inventory = event.getInventory();
        ItemStack left = inventory.getItem(0);
        ItemStack right = inventory.getItem(1);
        AnvilResult result = null;
        ItemStack fitted = parachute.anvil(left, right);
        if (fitted != null) {
            result = new AnvilResult(fitted, new ParachuteSettings(config).anvilCost(), 1);
        }
        for (int i = 0; result == null && i < anvilRules.size(); i++) {
            result = anvilRules.get(i).combine(left, right);
        }
        if (result == null && right != null && !right.getType().isAir()) {
            GadgetKind leftKind = PaperItems.kind(left);
            GadgetKind rightKind = PaperItems.kind(right);
            boolean bothHooks = leftKind == GadgetKind.GRAPPLING_HOOK && rightKind == GadgetKind.GRAPPLING_HOOK;
            if ((leftKind != null || rightKind != null) && !bothHooks) {
                event.setResult(null);
            }
            return;
        }
        if (result != null) {
            event.setResult(result.result());
            inventory.setRepairCost(result.cost());
            inventory.setRepairCostAmount(result.rightItemsUsed());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onGrindstone(PrepareGrindstoneEvent event) {
        ItemStack top = event.getInventory().getItem(0);
        ItemStack bottom = event.getInventory().getItem(1);
        ItemStack plain = PaperChestplates.grindstone(config, top, bottom);
        if (plain != null) {
            event.setResult(plain);
        } else if (PaperItems.kind(top) != null || PaperItems.kind(bottom) != null) {
            event.setResult(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onCraft(PrepareItemCraftEvent event) {
        Recipe recipe = event.getRecipe();
        ItemStack[] matrix = event.getInventory().getMatrix();
        if (recipe instanceof Keyed keyed && keyed.getKey().getNamespace().equals(GadgetSatchel.MOD_ID)) {
            String name = keyed.getKey().getKey();
            ItemStack result = null;
            for (CraftingRule rule : craftingRules) {
                result = rule.craft(name, matrix);
                if (result != null) {
                    break;
                }
            }
            event.getInventory().setResult(result);
            return;
        }
        for (ItemStack stack : matrix) {
            if (PaperItems.ours(stack)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }
}
