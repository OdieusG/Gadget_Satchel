package io.github.odieusg.gadgetsatchel.mixin;

import io.github.odieusg.gadgetsatchel.item.Workstations;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Builds our items from their recipes and keeps our items out of vanilla recipes (both grids). */
@Mixin(CraftingMenu.class)
abstract class CraftingMenuMixin {
    @ModifyVariable(method = "slotChangedCraftingGrid", ordinal = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/ResultContainer;setItem(ILnet/minecraft/world/item/ItemStack;)V"))
    private static ItemStack gadgetsatchel$result(ItemStack result, AbstractContainerMenu menu, Level level,
            Player player, CraftingContainer grid, ResultContainer resultSlots, RecipeHolder<CraftingRecipe> recipe) {
        return Workstations.crafting(result, grid.getItems());
    }
}
