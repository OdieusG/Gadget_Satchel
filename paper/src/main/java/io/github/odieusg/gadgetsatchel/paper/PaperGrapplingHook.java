package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.GrapplingHookSettings;
import io.github.odieusg.gadgetsatchel.core.HookPhysics;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The grappling hook on Paper. Same rules as the mod: see GrapplingHook in the shared code. */
final class PaperGrapplingHook implements Listener {
    private static final int MAX_PULL_TICKS = 200;
    private static final int FALL_GRACE_TICKS = 40;

    private final ConfigManager config;
    private final Map<UUID, Flight> flights = new HashMap<>();
    private final Map<UUID, Long> cooldownUntil = new HashMap<>();
    private final Map<UUID, Long> graceUntil = new HashMap<>();
    private long ticks;

    private static final class Flight {
        ItemDisplay blade;
        Vector position;
        Vector velocity;
        double travelled;
        boolean attached;
        Vector anchor;
        HookPhysics.Mode mode;
        int pullTicks;
        double[] lastPosition;
        int stillTicks;
    }

    PaperGrapplingHook(ConfigManager config) {
        this.config = config;
    }

    /** A new hook: PaperItems.create already leaves it unworn and stackable. */
    static ItemStack prepare(ItemStack stack, GrapplingHookSettings settings) {
        return stack;
    }

    /** A hook that has been thrown: its own item with a durability bar. */
    private static void wear(ItemStack stack, GrapplingHookSettings settings) {
        PaperItems.edit(stack, meta -> {
            if (meta instanceof Damageable damageable) {
                damageable.setMaxDamage(settings.durability());
            }
        });
    }

    ItemStack craft(String recipe, ItemStack[] matrix) {
        if (!recipe.equals("grappling_hook")) {
            return null;
        }
        GrapplingHookSettings settings = new GrapplingHookSettings(config);
        return settings.enabled() && settings.recipe()
                ? prepare(PaperItems.create(GadgetKind.GRAPPLING_HOOK, 0), settings) : new ItemStack(Material.AIR);
    }

    PaperWorkstations.AnvilResult anvil(ItemStack left, ItemStack right) {
        if (!PaperItems.is(left, GadgetKind.GRAPPLING_HOOK) || right == null || right.getType() != Material.IRON_INGOT
                || PaperItems.ours(right)) {
            return null;
        }
        GrapplingHookSettings settings = new GrapplingHookSettings(config);
        int damage = left.getItemMeta() instanceof Damageable d ? d.getDamage() : 0;
        if (damage <= 0) {
            return new PaperWorkstations.AnvilResult(null, 0, 0);
        }
        int ingots = Math.min(right.getAmount(), (damage + settings.repairPerIngot() - 1) / settings.repairPerIngot());
        int remaining = Math.max(0, damage - ingots * settings.repairPerIngot());
        if (remaining == 0) {
            // Fully repaired: as good as new, so it stacks with new hooks.
            return new PaperWorkstations.AnvilResult(PaperItems.create(GadgetKind.GRAPPLING_HOOK, 0), settings.anvilCost(), ingots);
        }
        ItemStack repaired = left.clone();
        PaperItems.edit(repaired, meta -> ((Damageable) meta).setDamage(remaining));
        return new PaperWorkstations.AnvilResult(repaired, settings.anvilCost(), ingots);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        ItemStack stack = event.getItem();
        if (!PaperItems.is(stack, GadgetKind.GRAPPLING_HOOK)) {
            return;
        }
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null
                && event.getClickedBlock().getType().isInteractable() && !event.getPlayer().isSneaking()) {
            return;
        }
        event.setCancelled(true);
        use(event.getPlayer(), stack, event.getHand());
    }

    private void use(Player player, ItemStack stack, EquipmentSlot hand) {
        GrapplingHookSettings settings = new GrapplingHookSettings(config);
        if (!settings.enabled()) {
            return;
        }
        UUID id = player.getUniqueId();
        Flight existing = flights.get(id);
        if (existing != null) {
            release(id, existing, false);
            return;
        }
        if (cooldownUntil.getOrDefault(id, 0L) > ticks) {
            return;
        }
        cooldownUntil.put(id, ticks + settings.cooldownTicks());
        player.setCooldown(stack.getType(), settings.cooldownTicks());
        Location eye = player.getEyeLocation();
        Flight flight = new Flight();
        flight.position = eye.toVector().add(eye.getDirection().multiply(0.6)).add(new Vector(0, -0.2, 0));
        flight.velocity = eye.getDirection().multiply(settings.throwSpeed());
        ItemStack blade = new ItemStack(Material.CARROT_ON_A_STICK);
        PaperItems.edit(blade, meta -> meta.setCustomModelData(GadgetKind.HOOK_BLADE_MODEL));
        flight.blade = player.getWorld().spawn(flight.position.toLocation(player.getWorld()), ItemDisplay.class, display -> {
            display.setItemStack(blade);
            display.setPersistent(false);
            display.addScoreboardTag(io.github.odieusg.gadgetsatchel.core.GadgetSatchel.MOD_ID + ".hook");
        });
        aim(flight);
        flights.put(id, flight);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_THROW, 0.8f, 1.4f);
        if (player.getGameMode() != GameMode.CREATIVE) {
            if (stack.getAmount() > 1 || stack.getMaxStackSize() > 1) {
                PaperItems.useOne(player, hand, stack);
            }
            wear(stack, settings);
            int damage = (stack.getItemMeta() instanceof Damageable d ? d.getDamage() : 0) + 1;
            if (damage >= settings.durability()) {
                player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0f, 1.0f);
                stack.setAmount(stack.getAmount() - 1);
            } else {
                PaperItems.edit(stack, meta -> ((Damageable) meta).setDamage(damage));
            }
            player.getInventory().setItem(hand, stack.getAmount() <= 0 ? null : stack);
        }
    }

    private static void aim(Flight flight) {
        Vector v = flight.velocity;
        float yaw = (float) Math.toDegrees(Math.atan2(-v.getX(), v.getZ()));
        float pitch = (float) Math.toDegrees(-Math.atan2(v.getY(), Math.sqrt(v.getX() * v.getX() + v.getZ() * v.getZ())));
        flight.blade.setRotation(yaw, pitch);
    }

    void tickAll(Iterable<? extends Player> players) {
        ticks++;
        for (Player player : players) {
            tick(player);
        }
    }

    private void tick(Player player) {
        UUID id = player.getUniqueId();
        Long grace = graceUntil.get(id);
        if (grace != null) {
            @SuppressWarnings("deprecation")
            boolean onGround = player.isOnGround();
            if (grace < ticks || onGround) {
                graceUntil.remove(id);
            } else {
                player.setFallDistance(0);
                PaperFloating.reset(player);
            }
        }
        Flight flight = flights.get(id);
        if (flight == null) {
            return;
        }
        GrapplingHookSettings settings = new GrapplingHookSettings(config);
        if (!settings.enabled() || player.isDead() || !flight.blade.isValid() || flight.blade.getWorld() != player.getWorld()) {
            release(id, flight, false);
            return;
        }
        if (!flight.attached) {
            fly(player, flight, settings);
        } else {
            pull(player, flight, settings);
        }
        if (flights.get(id) == flight) {
            rope(player, flight);
        }
    }

    private void fly(Player player, Flight flight, GrapplingHookSettings settings) {
        World world = player.getWorld();
        Location from = flight.position.toLocation(world);
        double length = flight.velocity.length();
        Vector direction = flight.velocity.clone().normalize();
        RayTraceResult block = world.rayTraceBlocks(from, direction, length, FluidCollisionMode.NEVER, true);
        double reach = block == null ? length : block.getHitPosition().distance(flight.position);
        RayTraceResult entity = reach > 0.01 ? world.rayTraceEntities(from, direction, reach, 0.3,
                e -> e instanceof LivingEntity && e != player && !e.isDead()
                        && !(e instanceof Player p && p.getGameMode() == GameMode.SPECTATOR)) : null;
        if (entity != null && entity.getHitEntity() != null) {
            hook(player, entity.getHitEntity(), settings);
            release(player.getUniqueId(), flight, false);
            return;
        }
        if (block != null) {
            flight.position = block.getHitPosition().subtract(direction.clone().multiply(0.15));
            flight.blade.teleport(flight.position.toLocation(world, flight.blade.getLocation().getYaw(), flight.blade.getLocation().getPitch()));
            flight.attached = true;
            flight.anchor = flight.position.clone();
            Location feet = player.getLocation();
            flight.mode = HookPhysics.mode(new double[] {feet.getX(), feet.getY(), feet.getZ()},
                    new double[] {flight.anchor.getX(), flight.anchor.getY(), flight.anchor.getZ()});
            world.playSound(player.getLocation(), Sound.BLOCK_CHAIN_PLACE, 1.0f, 1.2f);
            return;
        }
        flight.travelled += length;
        flight.position.add(flight.velocity);
        flight.velocity.add(new Vector(0, -0.02, 0));
        flight.blade.teleport(flight.position.toLocation(world));
        aim(flight);
        if (flight.travelled > settings.range()
                || !world.isChunkLoaded(flight.position.getBlockX() >> 4, flight.position.getBlockZ() >> 4)) {
            release(player.getUniqueId(), flight, false);
        }
    }

    private void hook(Player player, Entity target, GrapplingHookSettings settings) {
        if (target instanceof Player other) {
            if (!settings.pullPlayers() || !player.getWorld().getPVP()) {
                return;
            }
        }
        if (target instanceof LivingEntity living && settings.damage() > 0) {
            living.damage(settings.damage(), player);
        }
        Location t = target.getLocation();
        Location p = player.getLocation();
        double[] v = HookPhysics.yank(new double[] {t.getX(), t.getY(), t.getZ()}, new double[] {p.getX(), p.getY(), p.getZ()},
                settings.mobPullStrength());
        target.setVelocity(new Vector(v[0], v[1], v[2]));
        player.getWorld().playSound(p, Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 1.0f, 0.8f);
    }

    private void pull(Player player, Flight flight, GrapplingHookSettings settings) {
        Location location = player.getLocation();
        double[] feet = {location.getX(), location.getY(), location.getZ()};
        double[] anchor = {flight.anchor.getX(), flight.anchor.getY(), flight.anchor.getZ()};
        flight.pullTicks++;
        player.setFallDistance(0);
        PaperFloating.reset(player);
        @SuppressWarnings("deprecation")
        boolean onGround = player.isOnGround();
        if (player.isSneaking() && flight.pullTicks > 4) {
            release(player.getUniqueId(), flight, true);
            return;
        }
        flight.stillTicks = HookPhysics.stillThisTick(feet, flight.lastPosition) ? flight.stillTicks + 1 : 0;
        boolean stuck = HookPhysics.stuck(flight.stillTicks, flight.pullTicks);
        flight.lastPosition = feet;
        if (HookPhysics.arrived(feet, anchor, flight.mode, onGround, flight.pullTicks) || stuck
                || flight.pullTicks > MAX_PULL_TICKS
                || location.toVector().distanceSquared(flight.anchor) > Math.pow(settings.range() + 8, 2)) {
            if (flight.mode == HookPhysics.Mode.PULL && flight.anchor.getY() > location.getY() - 0.5) {
                Vector m = player.getVelocity();
                player.setVelocity(new Vector(m.getX() * 0.3, 0.45, m.getZ() * 0.3));
            }
            release(player.getUniqueId(), flight, true);
            return;
        }
        double[] v = flight.mode == HookPhysics.Mode.LOWER
                ? HookPhysics.lower(feet, anchor, settings.lowerSpeed())
                : HookPhysics.pull(feet, anchor, settings.pullSpeed());
        player.setVelocity(new Vector(v[0], v[1], v[2]));
    }

    private void rope(Player player, Flight flight) {
        World world = player.getWorld();
        Vector hand = player.getEyeLocation().toVector().add(new Vector(0, -0.35, 0));
        Vector end = flight.position;
        double length = hand.distance(end);
        int points = (int) Math.min(64, length / 0.5);
        Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(0x8B6A3E), 0.6f);
        for (int i = 1; i <= points; i++) {
            double t = i / (double) (points + 1);
            Vector p = hand.clone().add(end.clone().subtract(hand).multiply(t));
            world.spawnParticle(Particle.DUST, p.getX(), p.getY(), p.getZ(), 1, 0, 0, 0, 0, dust);
        }
    }

    private void release(UUID id, Flight flight, boolean grace) {
        flights.remove(id);
        if (flight.blade != null && flight.blade.isValid()) {
            flight.blade.remove();
        }
        if (grace) {
            graceUntil.put(id, ticks + FALL_GRACE_TICKS);
        }
    }

    @EventHandler
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL && event.getEntity() instanceof Player player
                && (flights.containsKey(player.getUniqueId()) || graceUntil.containsKey(player.getUniqueId()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        Flight flight = flights.get(id);
        if (flight != null) {
            release(id, flight, false);
        }
        cooldownUntil.remove(id);
        graceUntil.remove(id);
    }

    void stopAll() {
        for (Flight flight : flights.values()) {
            if (flight.blade != null) {
                flight.blade.remove();
            }
        }
        flights.clear();
    }
}
