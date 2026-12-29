package io.github.odieusg.gadgetsatchel.mixin;

import io.github.odieusg.gadgetsatchel.shield.FireballShield;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A small fireball hitting a shield with the fireball deflector, or a sent-back fireball hitting a mob. */
@Mixin(SmallFireball.class)
abstract class SmallFireballMixin {
    @Inject(method = "onHit", at = @At("HEAD"), cancellable = true)
    private void gadgetsatchel$deflect(HitResult hit, CallbackInfo ci) {
        if (FireballShield.onHit((Projectile) (Object) this, hit)) {
            ci.cancel();
        }
    }
}
