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
        if (GadgetSatchelRuntime.ticks() == 1 && Boolean.getBoolean("gadgetsatchel.audit")) {
            // Test runs only: apply every mixin now, so a broken one fails at start-up.
            org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit();
            io.github.odieusg.gadgetsatchel.GadgetSatchelCommon.LOGGER.info("Gadget Satchel mixin audit passed");
        }
    }

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void gadgetsatchel$stop(CallbackInfo ci) {
        GadgetSatchelRuntime.stop();
    }
}
