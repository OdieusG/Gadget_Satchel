package io.github.odieusg.gadgetsatchel.compass;

import io.github.odieusg.gadgetsatchel.GadgetSatchelRuntime;
import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.NetherCompassSettings;
import io.github.odieusg.gadgetsatchel.item.GadgetItems;
import io.github.odieusg.gadgetsatchel.item.Recipes;
import io.github.odieusg.gadgetsatchel.item.Workstations;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Nether compass: each right-click in the Nether switches between bastions and fortresses
 * and points at the nearest one no map or compass has found yet, for a blaze powder.
 * Right-clicking a lodestone does nothing (it can't be turned into a lodestone compass).
 */
public final class NetherCompass {
    private static final String LOOKING_FOR = "looking_for";
    private static final Map<UUID, Long> lastSearch = new HashMap<>();

    private NetherCompass() {
    }

    public static void register() {
        Workstations.addCraftingRule((result, grid) -> {
            if (!"nether_compass".equals(Recipes.marker(result))) {
                return null;
            }
            NetherCompassSettings settings = new NetherCompassSettings(GadgetSatchelRuntime.config());
            return settings.enabled() && settings.recipe()
                    ? prepare(GadgetItems.create(GadgetKind.NETHER_COMPASS, 0), settings) : ItemStack.EMPTY;
        });
    }

    public static ItemStack prepare(ItemStack stack, NetherCompassSettings settings) {
        GadgetItems.setLoreLine(stack, NetherCompassSettings.HINT_PREFIX,
                GadgetItems.line(NetherCompassSettings.hint(lookingFor(stack), settings.blazePowderPerSearch())));
        return stack;
    }

    private static String lookingFor(ItemStack stack) {
        CompoundTag data = GadgetItems.data(stack);
        return data == null ? "" : Compat.getString(data, LOOKING_FOR, "");
    }

    /** Right-click in the air (or on a block that does nothing with it). Always handled. */
    public static boolean use(ServerPlayer player, ItemStack stack, ConfigManager config) {
        NetherCompassSettings settings = new NetherCompassSettings(config);
        if (!settings.enabled()) {
            return true;
        }
        long now = GadgetSatchelRuntime.ticks();
        Long last = lastSearch.get(player.getUUID());
        if (last != null && now - last < Math.max(2, settings.cooldownTicks())) {
            return true; // also stops the second hand's packet from searching twice
        }
        lastSearch.put(player.getUUID(), now);
        ServerLevel level = Compat.serverLevel(player);
        if (!Compat.isNether(level)) {
            Compat.actionBar(player, Component.literal("The Nether compass only works in the Nether"));
            return true;
        }
        int cost = player.getAbilities().instabuild ? 0 : settings.blazePowderPerSearch();
        if (countPowder(player) < cost) {
            Compat.actionBar(player, Component.literal("A search needs " + cost + " blaze powder"));
            return true;
        }
        String next = NetherCompassSettings.next(lookingFor(stack));
        BlockPos found = Compat.findStructure(level, NetherCompassSettings.structureId(next), player.blockPosition(),
                settings.searchRegions());
        GadgetItems.useOne(player, stack); // a compass that has searched points its own way
        GadgetItems.edit(stack, tag -> tag.putString(LOOKING_FOR, next));
        prepare(stack, settings);
        Compat.pointCompass(stack, level, found);
        String label = NetherCompassSettings.label(next);
        if (found == null) {
            GadgetItems.setLoreLine(stack, NetherCompassSettings.TARGET_PREFIX, null);
            Compat.actionBar(player, Component.literal("No undiscovered " + label + " within "
                    + settings.searchRadius() + " blocks"));
            Compat.playSound(player, "minecraft:block.fire.extinguish", 0.5f, 1.4f);
            return true;
        }
        takePowder(player, cost);
        GadgetItems.setLoreLine(stack, NetherCompassSettings.TARGET_PREFIX,
                GadgetItems.line(NetherCompassSettings.TARGET_PREFIX + " a " + label));
        Compat.actionBar(player, Component.literal("Pointing to the nearest undiscovered " + label));
        Compat.playSound(player, "minecraft:item.lodestone_compass.lock", 1.0f, 0.8f);
        return true;
    }

    /** Right-click on a block: on a lodestone nothing happens; on anything else vanilla carries on. */
    public static boolean useOn(ServerPlayer player, BlockPos pos) {
        if (!Compat.isLodestone(Compat.serverLevel(player), pos)) {
            return false;
        }
        // The client guesses the compass got linked; send it the real inventory.
        player.containerMenu.sendAllDataToRemote();
        return true;
    }

    private static boolean isPowder(ItemStack stack) {
        return !stack.isEmpty() && GadgetItems.data(stack) == null && Compat.itemId(stack.getItem()).equals("minecraft:blaze_powder");
    }

    private static int countPowder(ServerPlayer player) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (isPowder(stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void takePowder(ServerPlayer player, int amount) {
        for (int slot = 0; slot < player.getInventory().getContainerSize() && amount > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (isPowder(stack)) {
                int taken = Math.min(amount, stack.getCount());
                stack.shrink(taken);
                amount -= taken;
            }
        }
    }

    public static void forget(UUID player) {
        lastSearch.remove(player);
    }
}
