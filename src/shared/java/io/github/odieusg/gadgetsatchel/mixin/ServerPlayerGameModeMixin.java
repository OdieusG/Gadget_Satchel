package io.github.odieusg.gadgetsatchel.mixin;

import io.github.odieusg.gadgetsatchel.item.ItemUse;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Right-clicks with our items (in the air or on a block), before vanilla handles the base item. */
@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void gadgetsatchel$useItem(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir) {
        if (ItemUse.use(player, hand, stack)) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void gadgetsatchel$useItemOn(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
            BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (ItemUse.useOn(player, hand, stack, hit)) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
