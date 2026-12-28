package io.github.odieusg.gadgetsatchel.compat;

import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.PermissionCheck;

import net.minecraft.commands.arguments.IntegerArgument;
import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

/** Small API differences between Minecraft versions (26.x side). */
public final class Compat {
    private Compat() {
    }

    public static int getInt(CompoundTag tag, String key, int fallback) {
        return tag.getIntOr(key, fallback);
    }

    public static boolean isOperator(ServerPlayer player) {
        return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    public static ArgumentType<Integer> intArg(int min) {
        return IntegerArgument.integer(min);
    }

    /** Who may use the operator-only /gadgetsatchel commands (gamemaster, like vanilla). */
    public static Predicate<CommandSourceStack> operatorRequirement() {
        return Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER));
    }

    public static boolean isOperator(CommandSourceStack source) {
        return source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    public static ArgumentType<String> greedyString() {
        return StringArgument.greedyString();
    }

    public static void sendResourcePack(ServerPlayer player, UUID id, String url, String hash, boolean required,
            Optional<Component> prompt) {
        player.connection.send(new ClientboundResourcePackPushPacket(id, url, hash, required, prompt));
    }
}
