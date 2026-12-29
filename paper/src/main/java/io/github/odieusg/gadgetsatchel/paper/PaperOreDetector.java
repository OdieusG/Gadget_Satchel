package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.Battery;
import io.github.odieusg.gadgetsatchel.core.Beam;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.OreDetectorSettings;
import io.github.odieusg.gadgetsatchel.core.OreList;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.FireworkEffectMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The ore detector on Paper. Same rules as the mod: see OreDetector in the shared code. */
final class PaperOreDetector {
    static final NamespacedKey CHARGE = PaperItems.key("charge");
    static final NamespacedKey LIGHT = PaperItems.key("light");

    private final ConfigManager config;
    private final Map<UUID, Held> held = new HashMap<>();
    private long ticks;

    private static final class Held {
        int slot;
        long charge;
        /** The charge saved on the item when we last read or wrote it; a different value means another item. */
        long stored;
        int light;
        boolean warned;
    }

    PaperOreDetector(ConfigManager config) {
        this.config = config;
    }

    static long charge(ItemStack stack, OreDetectorSettings settings) {
        long capacity = Battery.capacity(settings.batterySeconds());
        return Math.min(capacity, PaperItems.getLong(stack, CHARGE, capacity));
    }

    static ItemStack prepare(ItemStack stack, OreDetectorSettings settings) {
        if (PaperItems.getLong(stack, CHARGE, -1) >= 0) {
            write(stack, charge(stack, settings), Battery.capacity(settings.batterySeconds()));
        } else {
            // New and unused: a full battery, and it still stacks with other new detectors.
            PaperItems.edit(stack, meta -> PaperItems.setLoreLine(meta, "Battery: ", PaperItems.line("Battery: 100%")));
        }
        if (PaperItems.getInt(stack, LIGHT, -1) < 0) {
            setLight(stack, settings.offColor());
        }
        PaperItems.edit(stack, meta -> meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP));
        return stack;
    }

    static void write(ItemStack stack, long charge, long capacity) {
        PaperItems.edit(stack, meta -> {
            meta.getPersistentDataContainer().set(CHARGE, PersistentDataType.LONG, charge);
            if (meta instanceof Damageable damageable) {
                damageable.setMaxDamage(Battery.BAR_MAX);
                damageable.setDamage(Battery.damage(charge, capacity));
            }
            int percent = (int) Math.round(capacity == 0 ? 0 : charge * 100.0 / capacity);
            PaperItems.setLoreLine(meta, "Battery: ", PaperItems.line("Battery: " + percent + "%"));
        });
    }

    static void setLight(ItemStack stack, int color) {
        PaperItems.edit(stack, meta -> {
            meta.getPersistentDataContainer().set(LIGHT, PersistentDataType.INTEGER, color);
            if (meta instanceof FireworkEffectMeta firework) {
                firework.setEffect(FireworkEffect.builder().withColor(Color.fromRGB(color & 0xFFFFFF)).build());
            }
        });
    }

    /** Crafting: a new detector ("ore_detector") or a recharge ("ore_detector_refill_*"). */
    ItemStack craft(String recipe, ItemStack[] matrix) {
        if (!recipe.startsWith("ore_detector")) {
            return null;
        }
        OreDetectorSettings settings = new OreDetectorSettings(config);
        if (!settings.enabled()) {
            return new ItemStack(Material.AIR);
        }
        if (recipe.equals("ore_detector")) {
            return settings.recipe() ? prepare(PaperItems.create(GadgetKind.ORE_DETECTOR, 0), settings) : new ItemStack(Material.AIR);
        }
        ItemStack detector = null;
        int dust = 0;
        int blocks = 0;
        for (ItemStack stack : matrix) {
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            if (PaperItems.is(stack, GadgetKind.ORE_DETECTOR) && detector == null) {
                detector = stack;
            } else if (stack.getType() == Material.REDSTONE && !PaperItems.ours(stack)) {
                dust++;
            } else if (stack.getType() == Material.REDSTONE_BLOCK && !PaperItems.ours(stack)) {
                blocks++;
            } else {
                return new ItemStack(Material.AIR);
            }
        }
        if (detector == null || dust + blocks == 0) {
            return new ItemStack(Material.AIR);
        }
        long capacity = Battery.capacity(settings.batterySeconds());
        long charge = charge(detector, settings);
        if (charge >= capacity) {
            return new ItemStack(Material.AIR);
        }
        long charged = blocks > 0 ? capacity : Battery.add(charge, capacity, settings.redstoneChargePercent() * dust);
        if (charged >= capacity) {
            // Full again: as good as new, so it stacks with new detectors.
            return prepare(PaperItems.create(GadgetKind.ORE_DETECTOR, 0), settings);
        }
        ItemStack out = detector.clone();
        out.setAmount(1);
        write(out, charged, capacity);
        return out;
    }

    void tickAll(Iterable<? extends Player> players) {
        ticks++;
        for (Player player : players) {
            tick(player);
        }
    }

    private void tick(Player player) {
        OreDetectorSettings settings = new OreDetectorSettings(config);
        UUID id = player.getUniqueId();
        int slot = -1;
        ItemStack stack = null;
        if (settings.enabled()) {
            ItemStack main = player.getInventory().getItemInMainHand();
            ItemStack off = player.getInventory().getItemInOffHand();
            if (PaperItems.is(main, GadgetKind.ORE_DETECTOR)) {
                slot = player.getInventory().getHeldItemSlot();
                stack = main;
            } else if (PaperItems.is(off, GadgetKind.ORE_DETECTOR)) {
                slot = 40;
                stack = off;
            }
        }
        Held current = held.get(id);
        if (current != null && current.slot != slot) {
            flush(player, current, settings);
            held.remove(id);
            current = null;
        }
        if (current != null && stack != null && PaperItems.getLong(stack, CHARGE, -1) != current.stored) {
            // A different detector now sits in the same slot (swapped, recharged or replaced): start over.
            held.remove(id);
            current = null;
        }
        if (stack == null) {
            return;
        }
        if (stack.getAmount() > 1 || PaperItems.getLong(stack, CHARGE, -1) < 0) {
            // Holding it uses the battery, so it becomes its own item.
            stack = PaperItems.useOne(player, slot == 40 ? EquipmentSlot.OFF_HAND : EquipmentSlot.HAND, stack);
            held.remove(id);
            current = null;
        }
        long capacity = Battery.capacity(settings.batterySeconds());
        if (current == null) {
            current = new Held();
            current.slot = slot;
            current.charge = charge(stack, settings);
            current.stored = PaperItems.getLong(stack, CHARGE, -1);
            current.light = PaperItems.getInt(stack, LIGHT, settings.offColor());
            held.put(id, current);
        }
        if (player.getGameMode() != org.bukkit.GameMode.CREATIVE && current.charge > 0) {
            current.charge--;
        }
        boolean changed = false;
        int shown = stack.getItemMeta() instanceof Damageable d ? d.getDamage() : -1;
        if (Battery.damage(current.charge, capacity) != shown || current.stored < 0) {
            write(stack, current.charge, capacity);
            current.stored = current.charge;
            changed = true;
        }
        int color = current.light;
        if (current.charge <= 0) {
            color = settings.offColor();
            if (!current.warned) {
                current.warned = true;
                player.sendActionBar(Component.text("The ore detector's battery is empty. Craft it with redstone to charge it."));
            }
        } else {
            current.warned = false;
            if (ticks % settings.scanInterval() == 0) {
                color = scan(player, settings);
            }
        }
        if (color != current.light) {
            current.light = color;
            setLight(stack, color);
            changed = true;
        }
        if (changed) {
            player.getInventory().setItem(slot, stack);
        }
    }

    private int scan(Player player, OreDetectorSettings settings) {
        World world = player.getWorld();
        OreList ores = settings.ores();
        var eye = player.getEyeLocation();
        List<int[]> positions = Beam.positions(eye.getX(), eye.getY(), eye.getZ(), eye.getYaw(), eye.getPitch(), settings.range());
        String best = null;
        int bestRank = Integer.MAX_VALUE;
        for (int[] p : positions) {
            if (p[1] < world.getMinHeight() || p[1] >= world.getMaxHeight() || !world.isChunkLoaded(p[0] >> 4, p[2] >> 4)) {
                continue;
            }
            String blockId = world.getBlockAt(p[0], p[1], p[2]).getType().getKey().toString();
            int rank = ores.rank(blockId);
            if (rank >= 0 && rank < bestRank) {
                bestRank = rank;
                best = blockId;
                if (rank == 0) {
                    break;
                }
            }
        }
        return best == null ? settings.offColor() : ores.color(best);
    }

    private void flush(Player player, Held current, OreDetectorSettings settings) {
        ItemStack stack = player.getInventory().getItem(current.slot);
        if (PaperItems.is(stack, GadgetKind.ORE_DETECTOR) && PaperItems.getLong(stack, CHARGE, -1) == current.stored) {
            write(stack, current.charge, Battery.capacity(settings.batterySeconds()));
            setLight(stack, settings.offColor());
            player.getInventory().setItem(current.slot, stack);
        }
    }

    void forget(Player player) {
        Held current = held.remove(player.getUniqueId());
        if (current != null) {
            flush(player, current, new OreDetectorSettings(config));
        }
    }
}
