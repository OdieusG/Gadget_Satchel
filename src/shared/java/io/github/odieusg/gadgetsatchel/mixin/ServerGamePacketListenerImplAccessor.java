package io.github.odieusg.gadgetsatchel.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the grappling hook clear the "floating too long" counter while the rope is carrying the player. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerImplAccessor {
    @Accessor("aboveGroundTickCount")
    void gadgetsatchel$setAboveGroundTickCount(int ticks);
}
