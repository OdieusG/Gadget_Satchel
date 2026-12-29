package io.github.odieusg.gadgetsatchel.mixin;

import io.github.odieusg.gadgetsatchel.pet.PetUnit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Right-clicking a mob with a pet containment unit, before the mob's own interaction. */
@Mixin(Player.class)
abstract class PlayerMixin {
    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void gadgetsatchel$interactOn(Entity entity, InteractionHand hand, net.minecraft.world.phys.Vec3 location, CallbackInfoReturnable<InteractionResult> cir) {
        if ((Object) this instanceof ServerPlayer player && (PetUnit.interact(player, entity, hand)
                || io.github.odieusg.gadgetsatchel.pet.CreatureCatcher.interact(player, entity, hand))) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
