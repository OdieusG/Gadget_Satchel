package io.github.odieusg.gadgetsatchel.compat;

import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import com.mojang.brigadier.arguments.StringArgumentType;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/** Small API differences between Minecraft versions (Minecraft 1.21.4). */
public final class Compat {
    private Compat() {
    }

    public static int getInt(CompoundTag tag, String key, int fallback) {
        return tag.contains(key) ? tag.getInt(key) : fallback;
    }

    public static boolean isOperator(ServerPlayer player) {
        return player.hasPermissions(2);
    }

    public static ArgumentType<Integer> intArg(int min) {
        return IntegerArgumentType.integer(min);
    }

    /** Who may use the operator-only /gadgetsatchel commands (permission level 2, like vanilla). */
    public static Predicate<CommandSourceStack> operatorRequirement() {
        return Compat::isOperator;
    }

    public static boolean isOperator(CommandSourceStack source) {
        return source.hasPermission(2);
    }

    public static ArgumentType<String> greedyString() {
        return StringArgumentType.greedyString();
    }

    public static void sendResourcePack(ServerPlayer player, UUID id, String url, String hash, boolean required,
            Optional<Component> prompt) {
        player.connection.send(new ClientboundResourcePackPushPacket(id, url, hash, required, prompt));
    }
}
