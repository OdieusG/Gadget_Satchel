package io.github.odieusg.gadgetsatchel.mixin;

import io.github.odieusg.gadgetsatchel.bag.SleepingBag;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A player asleep in a sleeping bag has no bed block under them; don't wake them for it. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "checkBedExists", at = @At("HEAD"), cancellable = true)
    private void gadgetsatchel$bag(CallbackInfoReturnable<Boolean> cir) {
        if (SleepingBag.inBag((LivingEntity) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}
