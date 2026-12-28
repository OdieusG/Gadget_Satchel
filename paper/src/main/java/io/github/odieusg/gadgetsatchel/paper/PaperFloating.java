package io.github.odieusg.gadgetsatchel.paper;

import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Clears the server's "floating too long" counter while the grappling hook carries a player, so a
 * slow pull or lower doesn't get them kicked for flying. Paper has no API for this, so it reaches
 * the counter by name; if a future server renames it, the hook still works and only this is skipped.
 */
final class PaperFloating {
    private static boolean broken;
    private static Method getHandle;
    private static Field connection;
    private static Field counter;

    private PaperFloating() {
    }

    static void reset(Player player) {
        if (broken) {
            return;
        }
        try {
            if (getHandle == null) {
                getHandle = player.getClass().getMethod("getHandle");
            }
            Object handle = getHandle.invoke(player);
            if (connection == null) {
                connection = findField(handle.getClass(), "connection");
            }
            Object listener = connection.get(handle);
            if (counter == null) {
                counter = findField(listener.getClass(), "aboveGroundTickCount");
            }
            counter.setInt(listener, 0);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            broken = true;
        }
    }

    private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                Field field = c.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                // keep looking in the parent class
            }
        }
        throw new NoSuchFieldException(name);
    }
}
