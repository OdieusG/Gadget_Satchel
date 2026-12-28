package io.github.odieusg.gadgetsatchel.paper;

import org.bukkit.entity.Player;

import java.lang.reflect.Method;

/**
 * Which keys a player holds. Paper 1.21.3+ has Player#getCurrentInput(); on older servers the
 * client doesn't send mid-air jumps, so sneak stands in for jump.
 */
final class PaperInput {
    private static final Method CURRENT_INPUT = find(Player.class, "getCurrentInput");
    private static Method isJump;
    private static Method isForward;

    private PaperInput() {
    }

    private static Method find(Class<?> type, String name) {
        try {
            return type.getMethod(name);
        } catch (NoSuchMethodException exception) {
            return null;
        }
    }

    private static Object input(Player player) {
        if (CURRENT_INPUT == null) {
            return null;
        }
        try {
            return CURRENT_INPUT.invoke(player);
        } catch (ReflectiveOperationException exception) {
            return null;
        }
    }

    private static boolean read(Object input, String name) {
        try {
            Method method = name.equals("isJump") ? isJump : isForward;
            if (method == null) {
                method = input.getClass().getMethod(name);
                method.setAccessible(true);
                if (name.equals("isJump")) {
                    isJump = method;
                } else {
                    isForward = method;
                }
            }
            return (Boolean) method.invoke(input);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return false;
        }
    }

    static boolean jump(Player player) {
        Object input = input(player);
        return input == null ? player.isSneaking() : read(input, "isJump");
    }

    static boolean forward(Player player) {
        Object input = input(player);
        return input != null && read(input, "isForward");
    }
}
