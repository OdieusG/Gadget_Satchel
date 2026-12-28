package io.github.odieusg.gadgetsatchel.mixin;

import io.github.odieusg.gadgetsatchel.item.Workstations;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fits parachutes and repairs hooks in the anvil; the server's result shows on vanilla clients too. */
@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin {
    @Shadow
    @Final
    private DataSlot cost;

    @Shadow
    private int repairItemCountCost;

    @Inject(method = "createResult", at = @At("RETURN"))
    private void gadgetsatchel$result(CallbackInfo ci) {
        ItemCombinerMenuAccessor menu = (ItemCombinerMenuAccessor) this;
        Container inputs = menu.gadgetsatchel$inputSlots();
        Workstations.AnvilResult ours = Workstations.anvil(inputs.getItem(0), inputs.getItem(1));
        if (ours != null) {
            menu.gadgetsatchel$resultSlots().setItem(0, ours.result());
            cost.set(ours.result().isEmpty() ? 0 : ours.cost());
            repairItemCountCost = ours.rightItemsUsed();
            ((AnvilMenu) (Object) this).broadcastChanges();
        }
    }
}
