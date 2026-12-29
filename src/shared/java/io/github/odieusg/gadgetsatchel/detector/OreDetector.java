package io.github.odieusg.gadgetsatchel.detector;

import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.Battery;
import io.github.odieusg.gadgetsatchel.core.Beam;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.OreDetectorSettings;
import io.github.odieusg.gadgetsatchel.core.OreList;
import io.github.odieusg.gadgetsatchel.item.GadgetItems;
import io.github.odieusg.gadgetsatchel.item.Recipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The ore detector: while held, a 3x3 beam looks ahead and the light on the remote takes the
 * colour of the most valuable ore in it. No glow, no outlines, no distance. The battery drains
 * while held and shows as the item bar.
 */
public final class OreDetector {
    private static final String CHARGE = "charge";
    private static final String LIGHT = "light";

    /** What each player is holding right now, so the battery isn't written to the item every tick. */
    private static final Map<UUID, Held> held = new HashMap<>();

    private static final class Held {
        ItemStack stack;
        long charge;
        int light;
        boolean warnedEmpty;
    }

    private OreDetector() {
    }

    // ---------- the item ----------

    public static long charge(ItemStack stack, OreDetectorSettings settings) {
        CompoundTag data = GadgetItems.data(stack);
        long capacity = Battery.capacity(settings.batterySeconds());
        return data == null || !data.contains(CHARGE) ? capacity : Math.min(capacity, Compat.getLong(data, CHARGE, capacity));
    }

    /** Fills in the battery bar and light on a new or changed detector. */
    public static ItemStack prepare(ItemStack stack, OreDetectorSettings settings) {
        if (GadgetItems.data(stack).contains(CHARGE)) {
            write(stack, charge(stack, settings), Battery.capacity(settings.batterySeconds()));
        } else {
            // New and unused: a full battery, and it still stacks with other new detectors.
            GadgetItems.setLoreLine(stack, "Battery: ", GadgetItems.line("Battery: 100%"));
        }
        if (!GadgetItems.data(stack).contains(LIGHT)) {
            setLight(stack, settings.offColor());
        }
        Compat.hideExtraTooltip(stack);
        return stack;
    }

    private static void write(ItemStack stack, long charge, long capacity) {
        GadgetItems.edit(stack, tag -> tag.putLong(CHARGE, charge));
        stack.set(DataComponents.MAX_DAMAGE, Battery.BAR_MAX);
        stack.set(DataComponents.DAMAGE, Battery.damage(charge, capacity));
        int percent = (int) Math.round(capacity == 0 ? 0 : charge * 100.0 / capacity);
        GadgetItems.setLoreLine(stack, "Battery: ", GadgetItems.line("Battery: " + percent + "%"));
    }

    private static void setLight(ItemStack stack, int color) {
        GadgetItems.edit(stack, tag -> tag.putInt(LIGHT, color));
        Compat.setFireworkColor(stack, color);
    }

    // ---------- crafting ----------

    /** Crafting results: a new detector, or a recharge with redstone. */
    public static ItemStack craft(ItemStack result, List<ItemStack> grid, ConfigManager config) {
        String marker = Recipes.marker(result);
        if (marker == null || !marker.startsWith("ore_detector")) {
            return null;
        }
        OreDetectorSettings settings = new OreDetectorSettings(config);
        if (!settings.enabled()) {
            return ItemStack.EMPTY;
        }
        if (marker.equals("ore_detector")) {
            return settings.recipe() ? prepare(GadgetItems.create(GadgetKind.ORE_DETECTOR, 0), settings) : ItemStack.EMPTY;
        }
        // Recharge: one detector plus redstone dust or a redstone block, nothing else.
        ItemStack detector = null;
        int dust = 0;
        int blocks = 0;
        for (ItemStack stack : grid) {
            if (stack.isEmpty()) {
                continue;
            }
            if (GadgetItems.is(stack, GadgetKind.ORE_DETECTOR) && detector == null) {
                detector = stack;
            } else if (Compat.itemId(stack.getItem()).equals("minecraft:redstone") && GadgetItems.data(stack) == null) {
                dust++;
            } else if (Compat.itemId(stack.getItem()).equals("minecraft:redstone_block") && GadgetItems.data(stack) == null) {
                blocks++;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (detector == null || dust + blocks == 0) {
            return ItemStack.EMPTY;
        }
        long capacity = Battery.capacity(settings.batterySeconds());
        long charge = charge(detector, settings);
        if (charge >= capacity) {
            return ItemStack.EMPTY;
        }
        long charged = blocks > 0 ? capacity : Battery.add(charge, capacity, settings.redstoneChargePercent() * dust);
        if (charged >= capacity) {
            // Full again: as good as new, so it stacks with new detectors.
            return prepare(GadgetItems.create(GadgetKind.ORE_DETECTOR, 0), settings);
        }
        ItemStack out = detector.copy();
        out.setCount(1);
        write(out, charged, capacity);
        return out;
    }

    // ---------- the tick ----------

    public static void tick(ServerPlayer player, ConfigManager config, long tick) {
        OreDetectorSettings settings = new OreDetectorSettings(config);
        UUID id = player.getUUID();
        ItemStack stack = null;
        if (settings.enabled()) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack inHand = player.getItemInHand(hand);
                if (GadgetItems.is(inHand, GadgetKind.ORE_DETECTOR)) {
                    stack = inHand;
                    break;
                }
            }
        }
        Held current = held.get(id);
        if (current != null && current.stack != stack) {
            // Put down: save the battery into the item it came from.
            flush(current, settings);
            held.remove(id);
            current = null;
        }
        if (stack == null) {
            return;
        }
        if (stack.getCount() > 1 || !GadgetItems.data(stack).contains(CHARGE)) {
            // Holding it uses the battery, so it becomes its own item.
            GadgetItems.useOne(player, stack);
        }
        long capacity = Battery.capacity(settings.batterySeconds());
        if (current == null) {
            current = new Held();
            current.stack = stack;
            current.charge = charge(stack, settings);
            CompoundTag data = GadgetItems.data(stack);
            current.light = data == null ? settings.offColor() : Compat.getInt(data, LIGHT, settings.offColor());
            held.put(id, current);
        }
        if (!player.getAbilities().instabuild && current.charge > 0) {
            current.charge--;
        }
        int shownDamage = stack.getOrDefault(DataComponents.DAMAGE, 0);
        if (Battery.damage(current.charge, capacity) != shownDamage || stack.get(DataComponents.MAX_DAMAGE) == null) {
            write(stack, current.charge, capacity);
        }
        if (current.charge <= 0) {
            if (current.light != settings.offColor()) {
                current.light = settings.offColor();
                setLight(stack, current.light);
            }
            if (!current.warnedEmpty) {
                current.warnedEmpty = true;
                Compat.actionBar(player, Component.literal("The ore detector's battery is empty. Craft it with redstone to charge it."));
            }
            return;
        }
        current.warnedEmpty = false;
        if (tick % settings.scanInterval() != 0) {
            return;
        }
        int color = scan(player, settings);
        if (color != current.light) {
            current.light = color;
            setLight(stack, color);
        }
    }

    /** The light colour for what the beam sees now. */
    static int scan(ServerPlayer player, OreDetectorSettings settings) {
        ServerLevel level = Compat.serverLevel(player);
        OreList ores = settings.ores();
        List<int[]> positions = Beam.positions(player.getX(), player.getEyeY(), player.getZ(),
                player.getYRot(), player.getXRot(), settings.range());
        String best = null;
        int bestRank = Integer.MAX_VALUE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        List<String> seen = new ArrayList<>(1);
        for (int[] p : positions) {
            pos.set(p[0], p[1], p[2]);
            if (!level.isLoaded(pos)) {
                continue;
            }
            String blockId = Compat.blockId(level.getBlockState(pos));
            int rank = ores.rank(blockId);
            if (rank >= 0 && rank < bestRank) {
                bestRank = rank;
                best = blockId;
                if (rank == 0) {
                    break;
                }
            }
        }
        seen.clear();
        return best == null ? settings.offColor() : ores.color(best);
    }

    private static void flush(Held current, OreDetectorSettings settings) {
        if (current.stack != null && !current.stack.isEmpty() && GadgetItems.is(current.stack, GadgetKind.ORE_DETECTOR)) {
            write(current.stack, current.charge, Battery.capacity(settings.batterySeconds()));
            if (current.light != settings.offColor()) {
                setLight(current.stack, settings.offColor());
            }
        }
    }

    public static void forget(UUID player, ConfigManager config) {
        Held current = held.remove(player);
        if (current != null) {
            flush(current, new OreDetectorSettings(config));
        }
    }
}
