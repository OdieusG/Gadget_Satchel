package io.github.odieusg.gadgetsatchel.mixin;

import io.github.odieusg.gadgetsatchel.GadgetSatchelRuntime;
import io.github.odieusg.gadgetsatchel.bag.SleepingBag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Clicking (sleep) and hitting (pick up) a laid-out sleeping bag. */
@Mixin(Interaction.class)
abstract class InteractionMixin {
    @Inject(method = "skipAttackInteraction", at = @At("HEAD"), cancellable = true)
    private void gadgetsatchel$hit(Entity attacker, CallbackInfoReturnable<Boolean> cir) {
        if (SleepingBag.attacked((Entity) (Object) this, attacker)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void gadgetsatchel$use(Player player, InteractionHand hand, Vec3 location, CallbackInfoReturnable<InteractionResult> cir) {
        if (GadgetSatchelRuntime.config() != null
                && SleepingBag.interacted((Entity) (Object) this, player, GadgetSatchelRuntime.config())) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
