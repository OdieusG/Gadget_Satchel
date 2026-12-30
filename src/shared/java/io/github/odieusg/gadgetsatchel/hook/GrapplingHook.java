package io.github.odieusg.gadgetsatchel.hook;

import io.github.odieusg.gadgetsatchel.GadgetSatchelRuntime;
import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import io.github.odieusg.gadgetsatchel.core.GrapplingHookSettings;
import io.github.odieusg.gadgetsatchel.core.HookPhysics;
import io.github.odieusg.gadgetsatchel.item.GadgetItems;
import io.github.odieusg.gadgetsatchel.item.Recipes;
import io.github.odieusg.gadgetsatchel.item.Workstations;
import io.github.odieusg.gadgetsatchel.mixin.ServerGamePacketListenerImplAccessor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The grappling hook: a blade on a rope. Thrown with right-click; where it catches decides
 * what happens: above or ahead pulls you there, below lets you down gently (no fall damage),
 * a mob or player gets pulled to you.
 */
public final class GrapplingHook {
    public static final String HOOK_TAG = GadgetSatchel.MOD_ID + ".hook";
    private static final int MAX_PULL_TICKS = 200;
    private static final int FALL_GRACE_TICKS = 40;

    private static final Map<UUID, Flight> flights = new HashMap<>();
    private static final Map<UUID, Long> cooldownUntil = new HashMap<>();
    private static final Map<UUID, Long> graceUntil = new HashMap<>();

    private enum Stage { FLYING, ATTACHED }

    private static final class Flight {
        Display.ItemDisplay blade;
        Vec3 position;
        Vec3 velocity;
        double travelled;
        Stage stage = Stage.FLYING;
        Vec3 anchor;
        HookPhysics.Mode mode;
        int pullTicks;
        double[] lastPosition;
        int stillTicks;
    }

    private GrapplingHook() {
    }

    public static void register() {
        Workstations.addCraftingRule((result, grid) -> {
            if (!"grappling_hook".equals(Recipes.marker(result))) {
                return null;
            }
            GrapplingHookSettings settings = new GrapplingHookSettings(GadgetSatchelRuntime.config());
            return settings.enabled() && settings.recipe()
                    ? prepare(GadgetItems.create(GadgetKind.GRAPPLING_HOOK, 0), settings) : ItemStack.EMPTY;
        });
        Workstations.addAnvilRule((left, right) -> {
            if (!GadgetItems.is(left, GadgetKind.GRAPPLING_HOOK)
                    || !Compat.itemId(right.getItem()).equals("minecraft:iron_ingot") || GadgetItems.data(right) != null) {
                return null;
            }
            GrapplingHookSettings settings = new GrapplingHookSettings(GadgetSatchelRuntime.config());
            int damage = left.getOrDefault(DataComponents.DAMAGE, 0);
            if (damage <= 0) {
                return new Workstations.AnvilResult(ItemStack.EMPTY, 0, 0);
            }
            int ingots = Math.min(right.getCount(), (damage + settings.repairPerIngot() - 1) / settings.repairPerIngot());
            int remaining = Math.max(0, damage - ingots * settings.repairPerIngot());
            ItemStack repaired;
            if (remaining == 0) {
                // Fully repaired: as good as new, so it stacks with new hooks.
                repaired = prepare(GadgetItems.create(GadgetKind.GRAPPLING_HOOK, 0), settings);
            } else {
                repaired = left.copy();
                repaired.set(DataComponents.DAMAGE, remaining);
            }
            return new Workstations.AnvilResult(repaired, settings.anvilCost(), ingots);
        });
    }

    /** A new hook: no wear yet, and it stacks with other new hooks. */
    public static ItemStack prepare(ItemStack stack, GrapplingHookSettings settings) {
        return stack; // GadgetItems.create already leaves it unworn and stackable
    }

    /** A hook that has been thrown: its own item with a durability bar. */
    private static void wear(ServerPlayer player, ItemStack stack, GrapplingHookSettings settings) {
        if (stack.get(DataComponents.DAMAGE) == null || stack.getMaxStackSize() > 1 || stack.getCount() > 1) {
            GadgetItems.useOne(player, stack);
            stack.set(DataComponents.MAX_DAMAGE, settings.durability());
            stack.set(DataComponents.DAMAGE, 0);
        } else {
            stack.set(DataComponents.MAX_DAMAGE, settings.durability());
        }
    }

    // ---------- throwing ----------

    /** Right-click with the hook. Returns true when we handled it. */
    public static boolean use(ServerPlayer player, InteractionHand hand, ItemStack stack, ConfigManager config) {
        if (!GadgetItems.is(stack, GadgetKind.GRAPPLING_HOOK)) {
            return false;
        }
        GrapplingHookSettings settings = new GrapplingHookSettings(config);
        if (!settings.enabled()) {
            return true;
        }
        UUID id = player.getUUID();
        Flight existing = flights.get(id);
        if (existing != null) {
            release(id, existing, false);
            return true;
        }
        long now = GadgetSatchelRuntime.ticks();
        if (cooldownUntil.getOrDefault(id, 0L) > now) {
            return true;
        }
        cooldownUntil.put(id, now + settings.cooldownTicks());
        Compat.showCooldown(player, stack, settings.cooldownTicks());
        ServerLevel level = Compat.serverLevel(player);
        Flight flight = new Flight();
        flight.position = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.2, 0);
        flight.velocity = player.getLookAngle().scale(settings.throwSpeed());
        flight.blade = Compat.spawnItemDisplay(level, flight.position, bladeItem(), HOOK_TAG);
        aim(flight);
        flights.put(id, flight);
        Compat.playSound(player, "minecraft:item.trident.throw", 0.8f, 1.4f);
        if (!player.getAbilities().instabuild) {
            wear(player, stack, settings);
            int damage = stack.getOrDefault(DataComponents.DAMAGE, 0) + 1;
            if (damage >= settings.durability()) {
                Compat.playSound(player, "minecraft:entity.item.break", 1.0f, 1.0f);
                stack.shrink(1);
            } else {
                stack.set(DataComponents.DAMAGE, damage);
            }
        }
        return true;
    }

    private static ItemStack bladeItem() {
        ItemStack blade = new ItemStack(Compat.item("minecraft:carrot_on_a_stick"));
        Compat.setModel(blade, GadgetKind.HOOK_BLADE_MODEL);
        return blade;
    }

    private static void aim(Flight flight) {
        Vec3 v = flight.velocity;
        float yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z));
        float pitch = (float) Math.toDegrees(-Math.atan2(v.y, Math.sqrt(v.x * v.x + v.z * v.z)));
        flight.blade.setYRot(yaw);
        flight.blade.setXRot(pitch);
    }

    // ---------- the tick ----------

    public static void tick(ServerPlayer player, ConfigManager config) {
        UUID id = player.getUUID();
        Long grace = graceUntil.get(id);
        if (grace != null) {
            if (grace < GadgetSatchelRuntime.ticks() || player.onGround()) {
                graceUntil.remove(id);
            } else {
                player.fallDistance = 0;
                ((ServerGamePacketListenerImplAccessor) player.connection).gadgetsatchel$setAboveGroundTickCount(0);
            }
        }
        Flight flight = flights.get(id);
        if (flight == null) {
            return;
        }
        GrapplingHookSettings settings = new GrapplingHookSettings(config);
        if (!settings.enabled() || !player.isAlive() || flight.blade.isRemoved()
                || Compat.serverLevel(player) != flight.blade.level()) {
            release(id, flight, false);
            return;
        }
        if (flight.stage == Stage.FLYING) {
            fly(player, flight, settings);
        } else {
            pull(player, flight, settings);
        }
        if (flights.get(id) == flight) {
            rope(player, flight);
        }
    }

    private static void fly(ServerPlayer player, Flight flight, GrapplingHookSettings settings) {
        ServerLevel level = Compat.serverLevel(player);
        Vec3 from = flight.position;
        Vec3 to = from.add(flight.velocity);
        BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        EntityHitResult entityHit = hitEntity(level, player, from, end);
        if (entityHit != null) {
            hook(player, entityHit.getEntity(), settings);
            release(player.getUUID(), flight, false);
            return;
        }
        if (block.getType() != HitResult.Type.MISS) {
            Vec3 back = flight.velocity.normalize().scale(0.15);
            flight.position = block.getLocation().subtract(back);
            flight.blade.setPos(flight.position.x, flight.position.y, flight.position.z);
            flight.stage = Stage.ATTACHED;
            flight.anchor = flight.position;
            flight.mode = HookPhysics.mode(new double[] {player.getX(), player.getY(), player.getZ()},
                    new double[] {flight.anchor.x, flight.anchor.y, flight.anchor.z});
            Compat.playSound(player, "minecraft:block.chain.place", 1.0f, 1.2f);
            return;
        }
        flight.travelled += flight.velocity.length();
        flight.position = to;
        flight.velocity = flight.velocity.add(0, -0.02, 0);
        flight.blade.setPos(to.x, to.y, to.z);
        aim(flight);
        if (flight.travelled > settings.range() || !level.isLoaded(net.minecraft.core.BlockPos.containing(to))) {
            release(player.getUUID(), flight, false);
        }
    }

    private static EntityHitResult hitEntity(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        AABB box = new AABB(from, to).inflate(0.5);
        Entity best = null;
        double bestDistance = Double.MAX_VALUE;
        Vec3 bestPoint = null;
        for (Entity entity : level.getEntities(player, box, e -> e instanceof LivingEntity && e.isAlive() && e.isPickable()
                && !e.isSpectator())) {
            AABB hitbox = entity.getBoundingBox().inflate(0.3);
            var clip = hitbox.clip(from, to);
            if (clip.isPresent()) {
                double distance = from.distanceToSqr(clip.get());
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = entity;
                    bestPoint = clip.get();
                }
            } else if (hitbox.contains(from)) {
                best = entity;
                bestPoint = from;
                break;
            }
        }
        return best == null ? null : new EntityHitResult(best, bestPoint);
    }

    private static void hook(ServerPlayer player, Entity target, GrapplingHookSettings settings) {
        if (target instanceof Player other) {
            if (!settings.pullPlayers() || !Compat.canHurtPlayer(player, other)) {
                return;
            }
        }
        if (settings.damage() > 0) {
            Compat.hurtByPlayer(target, player, (float) settings.damage());
        }
        double[] v = HookPhysics.yank(new double[] {target.getX(), target.getY(), target.getZ()},
                new double[] {player.getX(), player.getY(), player.getZ()}, settings.mobPullStrength());
        Compat.setVelocity(target, v[0], v[1], v[2]);
        Compat.playSound(player, "minecraft:entity.fishing_bobber.retrieve", 1.0f, 0.8f);
    }

    private static void pull(ServerPlayer player, Flight flight, GrapplingHookSettings settings) {
        double[] feet = {player.getX(), player.getY(), player.getZ()};
        double[] anchor = {flight.anchor.x, flight.anchor.y, flight.anchor.z};
        flight.pullTicks++;
        player.fallDistance = 0;
        // The rope carries the player, so the server's "floating too long" check must not kick them.
        ((ServerGamePacketListenerImplAccessor) player.connection).gadgetsatchel$setAboveGroundTickCount(0);
        if (player.isShiftKeyDown() && flight.pullTicks > 4) {
            release(player.getUUID(), flight, true);
            return;
        }
        flight.stillTicks = HookPhysics.stillThisTick(feet, flight.lastPosition) ? flight.stillTicks + 1 : 0;
        boolean stuck = HookPhysics.stuck(flight.stillTicks, flight.pullTicks);
        flight.lastPosition = feet;
        if (HookPhysics.arrived(feet, anchor, flight.mode, player.onGround(), flight.pullTicks) || stuck
                || flight.pullTicks > MAX_PULL_TICKS
                || player.distanceToSqr(flight.anchor) > Math.pow(settings.range() + 8, 2)) {
            if (flight.mode == HookPhysics.Mode.PULL && flight.anchor.y > player.getY() - 0.5) {
                // A little hop at the end so you can step up onto the ledge.
                Vec3 m = player.getDeltaMovement();
                Compat.setVelocity(player, m.x * 0.3, 0.45, m.z * 0.3);
            }
            release(player.getUUID(), flight, true);
            return;
        }
        double[] v = flight.mode == HookPhysics.Mode.LOWER
                ? HookPhysics.lower(feet, anchor, settings.lowerSpeed())
                : HookPhysics.pull(feet, anchor, settings.pullSpeed());
        Compat.setVelocity(player, v[0], v[1], v[2]);
    }

    private static void rope(ServerPlayer player, Flight flight) {
        ServerLevel level = Compat.serverLevel(player);
        Vec3 hand = player.getEyePosition().add(0, -0.35, 0);
        Vec3 end = flight.position;
        double length = hand.distanceTo(end);
        int points = (int) Math.min(64, length / 0.5);
        for (int i = 1; i <= points; i++) {
            Vec3 p = hand.lerp(end, i / (double) (points + 1));
            Compat.ropeParticle(level, p.x, p.y, p.z);
        }
    }

    private static void release(UUID id, Flight flight, boolean grace) {
        flights.remove(id);
        if (flight.blade != null && !flight.blade.isRemoved()) {
            flight.blade.discard();
        }
        if (grace) {
            graceUntil.put(id, GadgetSatchelRuntime.ticks() + FALL_GRACE_TICKS);
        }
    }

    public static void forget(UUID id) {
        Flight flight = flights.get(id);
        if (flight != null) {
            release(id, flight, false);
        }
        cooldownUntil.remove(id);
        graceUntil.remove(id);
    }

    /** Removes hook blades left over from a crash or restart (they're not tied to any throw). */
    public static void sweep(ServerLevel level) {
        List<Entity> stray = new ArrayList<>();
        for (Entity entity : Compat.taggedEntities(level, HOOK_TAG)) {
            boolean live = false;
            for (Flight flight : flights.values()) {
                if (flight.blade == entity) {
                    live = true;
                    break;
                }
            }
            if (!live) {
                stray.add(entity);
            }
        }
        stray.forEach(Entity::discard);
    }

    public static void stopAll() {
        for (Iterator<Map.Entry<UUID, Flight>> it = flights.entrySet().iterator(); it.hasNext(); ) {
            Flight flight = it.next().getValue();
            if (flight.blade != null) {
                flight.blade.discard();
            }
            it.remove();
        }
    }
}
