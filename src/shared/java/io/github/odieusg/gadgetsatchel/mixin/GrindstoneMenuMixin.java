package io.github.odieusg.gadgetsatchel.mixin;

import io.github.odieusg.gadgetsatchel.item.Workstations;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Takes a parachute off a chestplate (when allowed) and keeps our items out of vanilla grinding. */
@Mixin(GrindstoneMenu.class)
abstract class GrindstoneMenuMixin {
    @Inject(method = "computeResult", at = @At("HEAD"), cancellable = true)
    private void gadgetsatchel$result(ItemStack top, ItemStack bottom, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack ours = Workstations.grindstone(top, bottom);
        if (ours != null) {
            cir.setReturnValue(ours);
        }
    }
}
