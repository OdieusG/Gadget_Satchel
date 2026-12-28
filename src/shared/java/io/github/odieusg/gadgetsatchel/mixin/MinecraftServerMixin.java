package io.github.odieusg.gadgetsatchel.mixin;

import io.github.odieusg.gadgetsatchel.GadgetSatchelRuntime;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/** Runs every item's tick once per server tick, and shuts the pack server down with the game. */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Inject(method = "tickServer", at = @At("TAIL"))
    private void gadgetsatchel$tick(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        GadgetSatchelRuntime.tick((MinecraftServer) (Object) this);
    }

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void gadgetsatchel$stop(CallbackInfo ci) {
        GadgetSatchelRuntime.stop();
    }
}
