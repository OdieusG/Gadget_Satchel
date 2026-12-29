package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import io.github.odieusg.gadgetsatchel.core.StackingSettings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Our items on Paper: vanilla items with our keys in their persistent data and a custom model number. */
final class PaperItems {
    static final NamespacedKey ITEM = key("item");
    static final NamespacedKey COLOR = key("color");

    private PaperItems() {
    }

    static NamespacedKey key(String name) {
        return new NamespacedKey(GadgetSatchel.MOD_ID, name);
    }

    static GadgetKind kind(ItemStack stack) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) {
            return null;
        }
        String id = stack.getItemMeta().getPersistentDataContainer().get(ITEM, PersistentDataType.STRING);
        return GadgetKind.byId(id);
    }

    /** True when the stack carries any of our keys (an item of ours or a fitted chestplate). */
    static boolean ours(ItemStack stack) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) {
            return false;
        }
        for (NamespacedKey key : stack.getItemMeta().getPersistentDataContainer().getKeys()) {
            if (key.getNamespace().equals(GadgetSatchel.MOD_ID)) {
                return true;
            }
        }
        return false;
    }

    static boolean is(ItemStack stack, GadgetKind kind) {
        return kind(stack) == kind;
    }

    static int getInt(ItemStack stack, NamespacedKey key, int fallback) {
        if (stack == null || !stack.hasItemMeta()) {
            return fallback;
        }
        Integer value = stack.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.INTEGER);
        return value == null ? fallback : value;
    }

    static long getLong(ItemStack stack, NamespacedKey key, long fallback) {
        if (stack == null || !stack.hasItemMeta()) {
            return fallback;
        }
        Long value = stack.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.LONG);
        return value == null ? fallback : value;
    }

    static void edit(ItemStack stack, Consumer<ItemMeta> editor) {
        ItemMeta meta = stack.getItemMeta();
        editor.accept(meta);
        stack.setItemMeta(meta);
    }

    /** Set when the plugin starts, for the stack size of new items. */
    static ConfigManager config;

    /** How many new, unused items share a slot. */
    static int freshStackSize() {
        return config == null ? 16 : new StackingSettings(config).stackSize();
    }

    static ItemStack create(GadgetKind kind, int color) {
        Material material = Material.matchMaterial(kind.baseItem());
        // An item can't stack and wear out at once, so a damageable base item loses its durability.
        ItemStack stack = material.getMaxDurability() > 0
                ? Bukkit.getItemFactory().createItemStack(kind.baseItem() + "[!minecraft:max_damage,!minecraft:damage]")
                : new ItemStack(material);
        edit(stack, meta -> {
            PersistentDataContainer data = meta.getPersistentDataContainer();
            data.set(ITEM, PersistentDataType.STRING, kind.id());
            if (kind.colored()) {
                data.set(COLOR, PersistentDataType.INTEGER, color);
            }
            meta.setCustomModelData(kind.model(color));
            String name = kind.colored() ? GadgetKind.colorName(color) + " " + kind.displayName() : kind.displayName();
            meta.itemName(Component.text(name));
            meta.setMaxStackSize(freshStackSize());
        });
        return stack;
    }

    /**
     * Call just before {@code stack} (from the player's {@code hand}) changes because it's being
     * used. It becomes one item that no longer stacks and goes back in the hand; the rest of its
     * stack moves to the inventory (or drops at the player's feet when there's no room). Returns
     * what is in the hand now.
     */
    static ItemStack useOne(Player player, EquipmentSlot hand, ItemStack stack) {
        int others = stack.getAmount() - 1;
        ItemStack rest = null;
        if (others > 0) {
            rest = stack.clone();
            rest.setAmount(others);
            stack.setAmount(1);
        }
        edit(stack, meta -> meta.setMaxStackSize(1));
        player.getInventory().setItem(hand, stack);
        if (rest != null) {
            for (ItemStack extra : player.getInventory().addItem(rest).values()) {
                player.getWorld().dropItem(player.getLocation(), extra);
            }
        }
        return player.getInventory().getItem(hand);
    }

    /** Lets a used item stack again once it's as good as new (an emptied unit). */
    static void makeFresh(ItemStack stack) {
        edit(stack, meta -> meta.setMaxStackSize(freshStackSize()));
    }

    static Component line(String text) {
        return Component.text(text, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false);
    }

    /** Replaces the lore line starting with {@code prefix} (or adds it); null removes it. */
    static void setLoreLine(ItemMeta meta, String prefix, Component line) {
        List<Component> lines = new ArrayList<>();
        List<Component> old = meta.lore();
        if (old != null) {
            for (Component existing : old) {
                String plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(existing);
                if (!plain.startsWith(prefix)) {
                    lines.add(existing);
                }
            }
        }
        if (line != null) {
            lines.add(line);
        }
        meta.lore(lines.isEmpty() ? null : lines);
    }
}
