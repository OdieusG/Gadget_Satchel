package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.JetpackRules;
import io.github.odieusg.gadgetsatchel.core.JetpackSettings;
import io.github.odieusg.gadgetsatchel.core.ParachuteSettings;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/** Chestplates carrying a parachute, a jetpack or both, on Paper. Same rules as Chestplates in the mod. */
final class PaperChestplates {
    private PaperChestplates() {
    }

    static boolean isChestplate(ItemStack stack) {
        return stack != null && PaperItems.kind(stack) == null && stack.getType().name().endsWith("_CHESTPLATE");
    }

    /** Names the chestplate after what's fitted, e.g. "Iron Chestplate with Jetpack and Parachute". */
    static void rename(ItemMeta meta, Material type) {
        PersistentDataContainer data = meta.getPersistentDataContainer();
        Integer uses = data.get(PaperParachute.USES, PersistentDataType.INTEGER);
        String suffix = JetpackRules.chestplateSuffix(data.has(PaperJetpack.FITTED, PersistentDataType.INTEGER),
                uses != null && uses > 0);
        meta.itemName(suffix.isEmpty() ? null : Component.translatable(type.translationKey()).append(Component.text(suffix)));
    }

    static ItemStack grindstone(ConfigManager config, ItemStack top, ItemStack bottom) {
        boolean topEmpty = top == null || top.getType().isAir();
        boolean bottomEmpty = bottom == null || bottom.getType().isAir();
        ItemStack only = topEmpty == bottomEmpty ? null : topEmpty ? bottom : top;
        if (only == null) {
            return null;
        }
        boolean parachute = new ParachuteSettings(config).grindstoneRemoval() && PaperParachute.uses(only) > 0;
        boolean jetpack = new JetpackSettings(config).grindstoneRemoval() && PaperJetpack.has(only);
        if (!parachute && !jetpack) {
            return null;
        }
        ItemStack plain = only.clone();
        if (parachute) {
            PaperParachute.setUses(plain, 0);
            PaperItems.edit(plain, meta -> meta.getPersistentDataContainer().set(PaperParachute.RETURN, PersistentDataType.BYTE, (byte) 1));
        }
        if (jetpack) {
            PaperJetpack.remove(plain);
            PaperItems.edit(plain, meta -> meta.getPersistentDataContainer().set(PaperJetpack.RETURN, PersistentDataType.BYTE, (byte) 1));
        }
        return plain;
    }

    /** Gives back the gadgets taken off chestplates that just came out of a grindstone. */
    static void returnGadgets(Player player) {
        ItemStack cursor = player.getItemOnCursor();
        if (hasMarker(cursor)) {
            ItemStack copy = cursor.clone();
            returnFrom(player, copy);
            player.setItemOnCursor(copy);
        }
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int slot = 0; slot < contents.length; slot++) {
            if (hasMarker(contents[slot])) {
                ItemStack copy = contents[slot].clone();
                returnFrom(player, copy);
                player.getInventory().setItem(slot, copy);
            }
        }
    }

    private static boolean hasMarker(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return false;
        }
        PersistentDataContainer data = stack.getItemMeta().getPersistentDataContainer();
        return data.has(PaperParachute.RETURN, PersistentDataType.BYTE) || data.has(PaperJetpack.RETURN, PersistentDataType.BYTE);
    }

    private static void returnFrom(Player player, ItemStack stack) {
        PersistentDataContainer data = stack.getItemMeta().getPersistentDataContainer();
        if (data.has(PaperParachute.RETURN, PersistentDataType.BYTE)) {
            give(player, PaperItems.create(GadgetKind.PARACHUTE, 0));
        }
        if (data.has(PaperJetpack.RETURN, PersistentDataType.BYTE)) {
            give(player, PaperItems.create(GadgetKind.JETPACK, 0));
        }
        PaperItems.edit(stack, meta -> {
            meta.getPersistentDataContainer().remove(PaperParachute.RETURN);
            meta.getPersistentDataContainer().remove(PaperJetpack.RETURN);
        });
    }

    private static void give(Player player, ItemStack stack) {
        for (ItemStack left : player.getInventory().addItem(stack).values()) {
            player.getWorld().dropItem(player.getLocation(), left);
        }
    }
}
