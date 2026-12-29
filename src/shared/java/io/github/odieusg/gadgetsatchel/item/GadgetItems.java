package io.github.odieusg.gadgetsatchel.item;

import io.github.odieusg.gadgetsatchel.GadgetSatchelRuntime;
import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import io.github.odieusg.gadgetsatchel.core.StackingSettings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Our items are vanilla items carrying a "gadgetsatchel" compound in their custom data and a
 * custom_model_data number for the resource pack.
 */
public final class GadgetItems {
    public static final String KEY = GadgetSatchel.MOD_ID;

    private GadgetItems() {
    }

    /** A copy of our data on the stack, or null when the stack isn't one of ours. */
    public static CompoundTag data(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null) {
            return null;
        }
        return Compat.getCompound(custom.copyTag(), KEY);
    }

    public static boolean hasData(ItemStack stack) {
        return data(stack) != null;
    }

    public static GadgetKind kind(ItemStack stack) {
        CompoundTag data = data(stack);
        return data == null ? null : GadgetKind.byId(Compat.getString(data, "item", ""));
    }

    public static boolean is(ItemStack stack, GadgetKind kind) {
        return kind(stack) == kind;
    }

    public static void edit(ItemStack stack, Consumer<CompoundTag> editor) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> {
            CompoundTag ours = Compat.getCompound(root, KEY);
            if (ours == null) {
                ours = new CompoundTag();
            }
            editor.accept(ours);
            root.put(KEY, ours);
        });
    }

    /** Removes {@code keys} from our data, and our data altogether when nothing else is left. */
    public static void remove(ItemStack stack, String... keys) {
        CompoundTag ours = data(stack);
        if (ours == null) {
            return;
        }
        for (String key : keys) {
            ours.remove(key);
        }
        if (ours.isEmpty()) {
            clear(stack);
        } else {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.put(KEY, ours));
        }
    }

    /** Removes our data from the stack (and the custom data component if nothing else is left). */
    public static void clear(ItemStack stack) {
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null) {
            return;
        }
        CompoundTag root = custom.copyTag();
        root.remove(KEY);
        if (root.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        }
    }

    /** A new item of {@code kind}. {@code color} only matters for colored items. */
    public static ItemStack create(GadgetKind kind, int color) {
        ItemStack stack = new ItemStack(Compat.item(kind.baseItem()));
        edit(stack, tag -> {
            tag.putString("item", kind.id());
            if (kind.colored()) {
                tag.putInt("color", color);
            }
        });
        Compat.setModel(stack, kind.model(color));
        String name = kind.colored() ? GadgetKind.colorName(color) + " " + kind.displayName() : kind.displayName();
        stack.set(DataComponents.ITEM_NAME, Component.literal(name));
        // A new item stacks with others just like it; it splits off once it's used (see useOne).
        // An item can't stack and wear out at once, so a damageable base item loses its durability here.
        if (stack.get(DataComponents.MAX_DAMAGE) != null) {
            stack.remove(DataComponents.DAMAGE);
            stack.remove(DataComponents.MAX_DAMAGE);
        }
        stack.set(DataComponents.MAX_STACK_SIZE, freshStackSize());
        return stack;
    }

    /** How many new, unused items share a slot. */
    public static int freshStackSize() {
        ConfigManager config = GadgetSatchelRuntime.config();
        return config == null ? 16 : new StackingSettings(config).stackSize();
    }

    /**
     * Call just before {@code stack} (in the player's hand) changes because it's being used. It
     * becomes one item that no longer stacks, and the rest of its stack moves to the inventory (or
     * drops at the player's feet when there's no room), so nothing is lost or copied.
     */
    public static void useOne(ServerPlayer player, ItemStack stack) {
        int others = stack.getCount() - 1;
        ItemStack rest = others > 0 ? stack.copy() : ItemStack.EMPTY;
        if (others > 0) {
            rest.setCount(others);
            stack.setCount(1);
        }
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        if (!rest.isEmpty()) {
            player.getInventory().add(rest);
            if (!rest.isEmpty()) {
                Compat.dropFrom(player, rest);
            }
        }
    }

    /** Lets a used item stack again once it's as good as new (an emptied unit). */
    public static void makeFresh(ItemStack stack) {
        stack.set(DataComponents.MAX_STACK_SIZE, freshStackSize());
    }

    public static int color(ItemStack stack) {
        CompoundTag data = data(stack);
        return data == null ? 0 : Compat.getInt(data, "color", 0);
    }

    /** A grey, non-italic tooltip line. */
    public static MutableComponent line(String text) {
        return Component.literal(text).withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY));
    }

    /** Replaces the lore line that starts with {@code prefix} (or adds it); null removes it. */
    public static void setLoreLine(ItemStack stack, String prefix, Component line) {
        ItemLore lore = stack.get(DataComponents.LORE);
        List<Component> lines = new ArrayList<>();
        if (lore != null) {
            for (Component existing : lore.lines()) {
                if (!existing.getString().startsWith(prefix)) {
                    lines.add(existing);
                }
            }
        }
        if (line != null) {
            lines.add(line);
        }
        if (lines.isEmpty()) {
            stack.remove(DataComponents.LORE);
        } else {
            stack.set(DataComponents.LORE, new ItemLore(lines));
        }
    }
}
