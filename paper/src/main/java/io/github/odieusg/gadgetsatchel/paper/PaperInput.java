package io.github.odieusg.gadgetsatchel.paper;

import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which keys a player holds. Paper 1.21.3+ has Player#getCurrentInput(); on older servers the
 * client doesn't send mid-air jumps or movement keys, so sneak stands in for jump.
 */
final class PaperInput {
    private static final Method CURRENT_INPUT = find(Player.class, "getCurrentInput");
    private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();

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
            Method method = METHODS.get(name);
            if (method == null) {
                method = input.getClass().getMethod(name);
                method.setAccessible(true);
                METHODS.put(name, method);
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

    /** Movement keys as {forward, strafe} (strafe 1 is left), or null when the server can't tell. */
    static int[] moveKeys(Player player) {
        Object input = input(player);
        if (input == null) {
            return null;
        }
        return new int[] {(read(input, "isForward") ? 1 : 0) - (read(input, "isBackward") ? 1 : 0),
                (read(input, "isLeft") ? 1 : 0) - (read(input, "isRight") ? 1 : 0)};
    }
}
