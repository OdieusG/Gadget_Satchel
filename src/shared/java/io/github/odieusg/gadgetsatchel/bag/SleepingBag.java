package io.github.odieusg.gadgetsatchel.bag;

import io.github.odieusg.gadgetsatchel.GadgetSatchelRuntime;
import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import io.github.odieusg.gadgetsatchel.core.SleepingBagSettings;
import io.github.odieusg.gadgetsatchel.item.GadgetItems;
import io.github.odieusg.gadgetsatchel.item.Recipes;
import io.github.odieusg.gadgetsatchel.item.Workstations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The sleeping bag: placed on the ground with right-click, slept in with another right-click,
 * picked up by hitting it. It skips the night like a bed but never sets your spawn, and never
 * explodes in the Nether or the End (you just can't sleep there).
 *
 * In the world it's two entities: an interaction box (what you click and hit) and an item
 * display one block above it that draws the laid-out bag.
 */
public final class SleepingBag {
    public static final String BAG_TAG = GadgetSatchel.MOD_ID + ".bag";
    public static final String DISPLAY_TAG = GadgetSatchel.MOD_ID + ".bag_display";
    private static final String COLOR_TAG = GadgetSatchel.MOD_ID + ".bag_color_";

    /** Players asleep in a bag, with the bag they're in. */
    private static final Map<UUID, UUID> sleepers = new HashMap<>();

    private SleepingBag() {
    }

    public static void register() {
        Workstations.addCraftingRule((result, grid) -> {
            String marker = Recipes.marker(result);
            if (marker == null || !marker.startsWith("sleeping_bag_")) {
                return null;
            }
            SleepingBagSettings settings = new SleepingBagSettings(GadgetSatchelRuntime.config());
            int color = GadgetKind.colorIndex(marker.substring("sleeping_bag_".length()));
            return settings.enabled() && settings.recipe() && color >= 0
                    ? GadgetItems.create(GadgetKind.SLEEPING_BAG, color) : ItemStack.EMPTY;
        });
    }

    // ---------- placing ----------

    public static boolean place(ServerPlayer player, InteractionHand hand, ItemStack stack, BlockHitResult hit,
            ConfigManager config) {
        SleepingBagSettings settings = new SleepingBagSettings(config);
        if (!settings.enabled()) {
            return true;
        }
        ServerLevel level = Compat.serverLevel(player);
        if (hit.getDirection() != Direction.UP) {
            return true;
        }
        Direction facing = player.getDirection();
        BlockPos foot = hit.getBlockPos().above();
        BlockPos head = foot.relative(facing);
        if (!free(level, foot) || !free(level, head)) {
            Compat.actionBar(player, Component.literal("There isn't room to lay the sleeping bag here."));
            return true;
        }
        Vec3 center = Vec3.atBottomCenterOf(foot).add(facing.getStepX() * 0.5, 0, facing.getStepZ() * 0.5);
        AABB space = new AABB(center.x - 1, center.y, center.z - 1, center.x + 1, center.y + 1, center.z + 1);
        if (!level.getEntities((Entity) null, space, e -> Compat.tags(e).contains(BAG_TAG)).isEmpty()) {
            Compat.actionBar(player, Component.literal("There's already a sleeping bag here."));
            return true;
        }
        int color = GadgetItems.color(stack);
        Interaction box = Compat.spawnInteraction(level, center, BAG_TAG, COLOR_TAG + color);
        box.setYRot(facing.toYRot());
        ItemStack look = new ItemStack(Compat.item("minecraft:paper"));
        Compat.setModel(look, GadgetKind.PLACED_BAG_MODEL + color);
        Entity display = Compat.spawnItemDisplay(level, center.add(0, 1, 0), look, DISPLAY_TAG);
        display.setYRot(facing.toYRot());
        Compat.playSound(player, "minecraft:block.wool.place", 1.0f, 0.9f);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return true;
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).canBeReplaced() && level.getFluidState(pos).isEmpty()
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    public static boolean isBag(Entity entity) {
        return entity instanceof Interaction && Compat.tags(entity).contains(BAG_TAG);
    }

    private static int color(Entity bag) {
        for (String tag : Compat.tags(bag)) {
            if (tag.startsWith(COLOR_TAG)) {
                try {
                    return Integer.parseInt(tag.substring(COLOR_TAG.length()));
                } catch (NumberFormatException ignored) {
                    return 0;
                }
            }
        }
        return 0;
    }

    // ---------- hitting (pick up) ----------

    /** Hitting the bag picks it up. Returns true when it was one of ours. */
    public static boolean attacked(Entity bag, Entity attacker) {
        if (!isBag(bag) || !(attacker instanceof ServerPlayer player)) {
            return false;
        }
        ServerLevel level = Compat.serverLevel(player);
        wakeSleepersOf(bag);
        for (Entity display : level.getEntities((Entity) null, bag.getBoundingBox().move(0, 1, 0).inflate(0.2),
                e -> Compat.tags(e).contains(DISPLAY_TAG))) {
            display.discard();
        }
        bag.discard();
        Compat.playSound(player, "minecraft:block.wool.break", 1.0f, 1.0f);
        if (!player.getAbilities().instabuild) {
            ItemStack item = GadgetItems.create(GadgetKind.SLEEPING_BAG, color(bag));
            Compat.dropAt(level, bag.position().add(0, 0.3, 0), item);
        }
        return true;
    }

    // ---------- sleeping ----------

    /** Right-clicking the bag. Returns true when it was one of ours. */
    public static boolean interacted(Entity bag, Player who, ConfigManager config) {
        if (!isBag(bag)) {
            return false;
        }
        if (!(who instanceof ServerPlayer player)) {
            return true;
        }
        SleepingBagSettings settings = new SleepingBagSettings(config);
        if (!settings.enabled() || player.isSleeping()) {
            return true;
        }
        ServerLevel level = Compat.serverLevel(player);
        Component refusal = Compat.sleepRefusal(level, BlockPos.containing(bag.position()));
        if (refusal != null) {
            Compat.actionBar(player, refusal);
            return true;
        }
        if (player.distanceToSqr(bag) > 9) {
            Compat.actionBar(player, Component.translatable("block.minecraft.bed.too_far_away"));
            return true;
        }
        if (sleepers.containsValue(bag.getUUID())) {
            Compat.actionBar(player, Component.translatable("block.minecraft.bed.occupied"));
            return true;
        }
        if (settings.monstersBlockSleep() && !player.isCreative() && Compat.monstersNearby(level, player)) {
            Compat.actionBar(player, Component.translatable("block.minecraft.bed.not_safe"));
            return true;
        }
        sleepers.put(player.getUUID(), bag.getUUID());
        Compat.sleepInBag(player, BlockPos.containing(bag.position()), settings.resetPhantomTimer());
        return true;
    }

    /** Whether {@code entity} is asleep in a bag (so the game doesn't wake them for lack of a bed). */
    public static boolean inBag(Entity entity) {
        return entity instanceof ServerPlayer && sleepers.containsKey(entity.getUUID());
    }

    public static void tick(ServerPlayer player) {
        UUID bag = sleepers.get(player.getUUID());
        if (bag == null) {
            return;
        }
        Entity entity = Compat.serverLevel(player).getEntity(bag);
        if (!player.isSleeping() || entity == null || entity.isRemoved()) {
            sleepers.remove(player.getUUID());
            if (player.isSleeping()) {
                Compat.wake(player);
            }
        }
    }

    private static void wakeSleepersOf(Entity bag) {
        sleepers.entrySet().removeIf(entry -> {
            if (!entry.getValue().equals(bag.getUUID())) {
                return false;
            }
            Entity sleeper = Compat.serverLevel(bag).getEntity(entry.getKey());
            if (sleeper instanceof ServerPlayer player && player.isSleeping()) {
                Compat.wake(player);
            }
            return true;
        });
    }

    public static void forget(UUID player) {
        sleepers.remove(player);
    }
}
