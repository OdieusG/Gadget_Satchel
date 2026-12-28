package io.github.odieusg.gadgetsatchel.mixin;

import io.github.odieusg.gadgetsatchel.item.Workstations;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Builds our items from their recipes and keeps our items out of vanilla recipes (both grids). */
@Mixin(CraftingMenu.class)
abstract class CraftingMenuMixin {
    @Inject(method = "slotChangedCraftingGrid", at = @At("TAIL"))
    private static void gadgetsatchel$result(AbstractContainerMenu menu, ServerLevel level, Player player, CraftingContainer grid,
            ResultContainer resultSlots, RecipeHolder<CraftingRecipe> recipe, CallbackInfo ci) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ItemStack current = resultSlots.getItem(0);
        ItemStack ours = Workstations.crafting(current, grid.getItems());
        if (ours != current) {
            resultSlots.setItem(0, ours);
            menu.setRemoteSlot(0, ours);
            serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), 0, ours));
        }
    }
}
