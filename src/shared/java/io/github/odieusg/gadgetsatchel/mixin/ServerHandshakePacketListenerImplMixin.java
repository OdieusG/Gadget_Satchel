package io.github.odieusg.gadgetsatchel.mixin;

import io.github.odieusg.gadgetsatchel.pack.PackSender;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.handshake.ClientIntentionPacket;
import net.minecraft.server.network.ServerHandshakePacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers the address a player typed to join, so the pack link can use the same address. */
@Mixin(ServerHandshakePacketListenerImpl.class)
abstract class ServerHandshakePacketListenerImplMixin {
    @Shadow
    @Final
    private Connection connection;

    @Inject(method = "handleIntention", at = @At("HEAD"))
    private void gadgetsatchel$rememberHost(ClientIntentionPacket packet, CallbackInfo ci) {
        PackSender.rememberHost(connection.getRemoteAddress(), packet.hostName());
    }
}
