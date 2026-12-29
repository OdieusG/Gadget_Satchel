package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.JetpackRules;
import io.github.odieusg.gadgetsatchel.core.JetpackSettings;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The jetpack on Paper. Same rules as the mod: see Jetpack in the shared code. */
final class PaperJetpack implements Listener {
    static final NamespacedKey FITTED = PaperItems.key("jetpack");
    static final NamespacedKey FUEL = PaperItems.key("jetpack_fuel");
    static final NamespacedKey RETURN = PaperItems.key("return_jetpack");
    private static final int FLYING_GRACE_TICKS = 10;

    private static final class State {
        int heldTicks;
        int burnt;
        int sinceThrust = Integer.MAX_VALUE;
        boolean thrustLastTick;
        boolean toldEmpty;
        double[] last;
    }

    private final ConfigManager config;
    private final PaperParachute parachute;
    private final Map<UUID, State> states = new HashMap<>();

    PaperJetpack(ConfigManager config, PaperParachute parachute) {
        this.config = config;
        this.parachute = parachute;
    }

    // ---------- items ----------

    ItemStack craft(String recipe, ItemStack[] matrix) {
        if (!recipe.equals("jetpack") && !recipe.equals("fuel_cell")) {
            return null;
        }
        JetpackSettings settings = new JetpackSettings(config);
        if (recipe.equals("jetpack")) {
            return settings.enabled() && settings.recipe() ? PaperItems.create(GadgetKind.JETPACK, 0) : new ItemStack(Material.AIR);
        }
        return settings.enabled() && settings.fuelRecipe()
                ? prepareFuelCell(PaperItems.create(GadgetKind.FUEL_CELL, 0), settings) : new ItemStack(Material.AIR);
    }

    static ItemStack prepareFuelCell(ItemStack stack, JetpackSettings settings) {
        PaperItems.edit(stack, meta -> {
            meta.setMaxStackSize(settings.fuelCellStackSize());
            PaperItems.setLoreLine(meta, "Fuel for ", PaperItems.line("Fuel for " + settings.secondsPerCell()
                    + " seconds of jetpack flight"));
        });
        return stack;
    }

    PaperWorkstations.AnvilResult anvil(ItemStack left, ItemStack right) {
        JetpackSettings settings = new JetpackSettings(config);
        if (!settings.enabled() || !PaperItems.is(right, GadgetKind.JETPACK) || !PaperChestplates.isChestplate(left)
                || has(left)) {
            return null;
        }
        return new PaperWorkstations.AnvilResult(fit(left), settings.anvilCost(), 1);
    }

    static boolean has(ItemStack stack) {
        return PaperItems.getInt(stack, FITTED, 0) > 0;
    }

    static int fuel(ItemStack stack) {
        return PaperItems.getInt(stack, FUEL, 0);
    }

    static ItemStack fit(ItemStack chestplate) {
        ItemStack result = chestplate.clone();
        result.setAmount(1);
        PaperItems.edit(result, meta -> {
            meta.getPersistentDataContainer().set(FITTED, PersistentDataType.INTEGER, 1);
            meta.getPersistentDataContainer().set(FUEL, PersistentDataType.INTEGER, 0);
            PaperChestplates.rename(meta, chestplate.getType());
            PaperItems.setLoreLine(meta, JetpackSettings.FUEL_LINE_PREFIX, PaperItems.line(JetpackSettings.fuelLine(0)));
        });
        return result;
    }

    static void remove(ItemStack stack) {
        PaperItems.edit(stack, meta -> {
            meta.getPersistentDataContainer().remove(FITTED);
            meta.getPersistentDataContainer().remove(FUEL);
            PaperItems.setLoreLine(meta, JetpackSettings.FUEL_LINE_PREFIX, null);
            PaperChestplates.rename(meta, stack.getType());
        });
    }

    private static void setFuel(ItemStack stack, int ticks) {
        PaperItems.edit(stack, meta -> {
            meta.getPersistentDataContainer().set(FUEL, PersistentDataType.INTEGER, Math.max(0, ticks));
            PaperItems.setLoreLine(meta, JetpackSettings.FUEL_LINE_PREFIX, PaperItems.line(JetpackSettings.fuelLine(ticks)));
        });
    }

    // ---------- flying ----------

    boolean isFlying(Player player) {
        State state = states.get(player.getUniqueId());
        return state != null && state.sinceThrust < FLYING_GRACE_TICKS;
    }

    @SuppressWarnings("deprecation")
    void tick(Player player) {
        JetpackSettings settings = new JetpackSettings(config);
        UUID id = player.getUniqueId();
        ItemStack chest = player.getInventory().getChestplate();
        boolean fitted = settings.enabled() && chest != null && has(chest);
        State state = states.get(id);
        if (!fitted && state == null) {
            return;
        }
        if (state == null) {
            state = new State();
            states.put(id, state);
        }
        boolean airborne = !player.isOnGround() && !player.isInWater() && !player.isFlying() && !player.isGliding()
                && !player.isInsideVehicle() && player.getGameMode() != GameMode.SPECTATOR && !player.isDead()
                && !player.isSleeping() && !player.isClimbing();
        boolean key = PaperInput.jump(player);
        state.heldTicks = fitted && airborne && key ? state.heldTicks + 1 : 0;
        boolean thrust = false;
        boolean changed = false;
        if (fitted && state.heldTicks > settings.startDelayTicks()) {
            int fuel = fuel(chest) - state.burnt;
            if (fuel <= 0) {
                changed |= flush(chest, state);
                int cellsLeft = takeCell(player);
                if (cellsLeft >= 0) {
                    fuel = settings.ticksPerCell();
                    setFuel(chest, fuel);
                    changed = true;
                    player.getWorld().playSound(player.getLocation(), Sound.ITEM_BOTTLE_EMPTY, 0.8f, 0.8f);
                    player.sendActionBar(Component.text("Loaded a fuel cell (" + cellsLeft
                            + (cellsLeft == 1 ? " cell" : " cells") + " left)"));
                }
            }
            if (fuel > 0) {
                thrust = true;
                state.toldEmpty = false;
            } else if (!state.toldEmpty) {
                state.toldEmpty = true;
                player.getWorld().playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.7f, 1.2f);
                player.sendActionBar(Component.text("Jetpack out of fuel"));
            }
        }
        if (thrust) {
            state.burnt++;
            state.sinceThrust = 0;
            fly(player, state, settings);
            if (state.burnt >= 20) {
                changed |= flush(chest, state);
            }
        } else {
            if (chest != null) {
                changed |= flush(chest, state);
            }
            state.burnt = 0;
            state.last = null;
            if (state.sinceThrust < Integer.MAX_VALUE) {
                state.sinceThrust++;
            }
            if (state.thrustLastTick && fitted && airborne && key && fuel(chest) <= 0 && settings.parachuteOnEmpty()
                    && parachute.forceOpen(player)) {
                state.sinceThrust = Integer.MAX_VALUE;
            }
        }
        if (changed) {
            player.getInventory().setChestplate(chest);
        }
        state.thrustLastTick = thrust;
        if (!fitted && state.sinceThrust == Integer.MAX_VALUE) {
            states.remove(id);
        }
    }

    private void fly(Player player, State state, JetpackSettings settings) {
        Location at = player.getLocation();
        double[] here = {at.getX(), at.getY(), at.getZ()};
        double[] last = state.last;
        state.last = here;
        Vector motion = player.getVelocity();
        double mx = last == null ? motion.getX() : here[0] - last[0];
        double my = last == null ? motion.getY() : here[1] - last[1];
        double mz = last == null ? motion.getZ() : here[2] - last[2];
        double vy = JetpackRules.climb(my, settings.acceleration(), settings.climbSpeed());
        double vx;
        double vz;
        int[] keys = PaperInput.moveKeys(player);
        double speed = settings.flyingSpeed();
        if (keys != null) {
            double[] next = JetpackRules.steer(mx, mz, at.getYaw(), keys[0], keys[1], speed);
            vx = next[0];
            vz = next[1];
        } else {
            vx = mx * 0.95;
            vz = mz * 0.95;
            double flat = Math.sqrt(vx * vx + vz * vz);
            if (flat > speed && flat > 0) {
                vx *= speed / flat;
                vz *= speed / flat;
            }
        }
        player.setVelocity(new Vector(vx, vy, vz));
        player.setFallDistance(0);
        PaperFloating.reset(player);
        if (state.burnt % 2 == 0) {
            double yaw = Math.toRadians(at.getYaw());
            Location exhaust = new Location(player.getWorld(), here[0] + Math.sin(yaw) * 0.35, here[1] + 0.7,
                    here[2] - Math.cos(yaw) * 0.35);
            player.getWorld().spawnParticle(Particle.FLAME, exhaust, 2, 0.12, 0.05, 0.12, 0.01);
            player.getWorld().spawnParticle(Particle.SMOKE, exhaust, 1, 0.12, 0.05, 0.12, 0.01);
        }
        if (state.burnt % 10 == 1) {
            player.getWorld().playSound(at, Sound.BLOCK_FIRE_AMBIENT, 0.7f, 1.6f);
        }
    }

    /** Writes the burnt fuel to the chestplate; true when it changed. */
    private static boolean flush(ItemStack chest, State state) {
        boolean changed = false;
        if (state.burnt > 0 && has(chest)) {
            setFuel(chest, fuel(chest) - state.burnt);
            changed = true;
        }
        state.burnt = 0;
        return changed;
    }

    private static int takeCell(Player player) {
        int taken = -1;
        int left = 0;
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack stack = contents[slot];
            if (!PaperItems.is(stack, GadgetKind.FUEL_CELL)) {
                continue;
            }
            if (taken < 0) {
                stack.setAmount(stack.getAmount() - 1);
                player.getInventory().setItem(slot, stack.getAmount() > 0 ? stack : null);
                taken = 0;
            }
            left += stack.getAmount();
        }
        return taken < 0 ? -1 : left;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        states.remove(event.getPlayer().getUniqueId());
    }
}
