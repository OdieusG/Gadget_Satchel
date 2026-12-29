package io.github.odieusg.gadgetsatchel.jetpack;

import io.github.odieusg.gadgetsatchel.GadgetSatchelRuntime;
import io.github.odieusg.gadgetsatchel.compat.Compat;
import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.JetpackRules;
import io.github.odieusg.gadgetsatchel.core.JetpackSettings;
import io.github.odieusg.gadgetsatchel.item.Chestplates;
import io.github.odieusg.gadgetsatchel.item.GadgetItems;
import io.github.odieusg.gadgetsatchel.item.Recipes;
import io.github.odieusg.gadgetsatchel.item.Workstations;
import io.github.odieusg.gadgetsatchel.mixin.ServerGamePacketListenerImplAccessor;
import io.github.odieusg.gadgetsatchel.parachute.Parachute;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The jetpack: fused onto a chestplate in an anvil (next to a parachute if it has one). Hold jump
 * in the air to fly up (sneak on Minecraft 1.21.1), steer with the movement keys. Burns fuel cells
 * from the inventory; when the last one runs dry in mid-air, the chestplate's parachute opens.
 */
public final class Jetpack {
    private static final String FITTED = "jetpack";
    /** Ticks of flight left in the loaded cell. */
    private static final String FUEL = "jetpack_fuel";
    /** Set on a chestplate a grindstone just took the jetpack off; the jetpack item is handed back. */
    public static final String RETURN_MARKER = "return_jetpack";
    /** Ticks after the last burst that the player still counts as flying (keeps the parachute shut). */
    private static final int FLYING_GRACE_TICKS = 10;

    private static final class State {
        int heldTicks;
        /** Fuel burnt since it was last written to the chestplate. */
        int burnt;
        int sinceThrust = Integer.MAX_VALUE;
        boolean thrustLastTick;
        boolean toldEmpty;
        double[] last;
    }

    private static final Map<UUID, State> states = new HashMap<>();

    private Jetpack() {
    }

    public static void register() {
        Workstations.addCraftingRule((result, grid) -> {
            String marker = Recipes.marker(result);
            if (!"jetpack".equals(marker) && !"fuel_cell".equals(marker)) {
                return null;
            }
            JetpackSettings settings = new JetpackSettings(GadgetSatchelRuntime.config());
            if ("jetpack".equals(marker)) {
                return settings.enabled() && settings.recipe() ? GadgetItems.create(GadgetKind.JETPACK, 0) : ItemStack.EMPTY;
            }
            return settings.enabled() && settings.fuelRecipe()
                    ? prepareFuelCell(GadgetItems.create(GadgetKind.FUEL_CELL, 0), settings) : ItemStack.EMPTY;
        });
        Workstations.addAnvilRule((left, right) -> {
            JetpackSettings settings = new JetpackSettings(GadgetSatchelRuntime.config());
            if (!settings.enabled() || !GadgetItems.is(right, GadgetKind.JETPACK) || !Parachute.isChestplate(left)
                    || has(left)) {
                return null;
            }
            return new Workstations.AnvilResult(fit(left), settings.anvilCost(), 1);
        });
    }

    public static ItemStack prepareFuelCell(ItemStack stack, JetpackSettings settings) {
        stack.set(DataComponents.MAX_STACK_SIZE, settings.fuelCellStackSize());
        GadgetItems.setLoreLine(stack, "Fuel for ", GadgetItems.line("Fuel for " + settings.secondsPerCell()
                + " seconds of jetpack flight"));
        return stack;
    }

    // ---------- the chestplate ----------

    public static boolean has(ItemStack stack) {
        CompoundTag data = GadgetItems.data(stack);
        return data != null && Compat.getInt(data, FITTED, 0) > 0;
    }

    public static int fuel(ItemStack stack) {
        CompoundTag data = GadgetItems.data(stack);
        return data == null ? 0 : Compat.getInt(data, FUEL, 0);
    }

    public static ItemStack fit(ItemStack chestplate) {
        ItemStack result = chestplate.copy();
        result.setCount(1);
        GadgetItems.edit(result, tag -> {
            tag.putInt(FITTED, 1);
            tag.putInt(FUEL, 0);
        });
        Chestplates.rename(result);
        GadgetItems.setLoreLine(result, JetpackSettings.FUEL_LINE_PREFIX, GadgetItems.line(JetpackSettings.fuelLine(0)));
        return result;
    }

    public static void remove(ItemStack stack) {
        GadgetItems.remove(stack, FITTED, FUEL);
        GadgetItems.setLoreLine(stack, JetpackSettings.FUEL_LINE_PREFIX, null);
        Chestplates.rename(stack);
    }

    private static void setFuel(ItemStack stack, int ticks) {
        GadgetItems.edit(stack, tag -> tag.putInt(FUEL, Math.max(0, ticks)));
        GadgetItems.setLoreLine(stack, JetpackSettings.FUEL_LINE_PREFIX, GadgetItems.line(JetpackSettings.fuelLine(ticks)));
    }

    // ---------- flying ----------

    /** True while the player is flying on the jetpack (or just let go), so the parachute stays shut. */
    public static boolean isFlying(ServerPlayer player) {
        State state = states.get(player.getUUID());
        return state != null && state.sinceThrust < FLYING_GRACE_TICKS;
    }

    public static void tick(ServerPlayer player, ConfigManager config) {
        JetpackSettings settings = new JetpackSettings(config);
        UUID id = player.getUUID();
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        boolean fitted = settings.enabled() && has(chest);
        State state = states.get(id);
        if (!fitted && state == null) {
            return;
        }
        if (state == null) {
            state = new State();
            states.put(id, state);
        }
        boolean airborne = !player.onGround() && !player.isInWater() && !player.getAbilities().flying
                && !player.isFallFlying() && !player.isPassenger() && !player.isSpectator() && player.isAlive()
                && !player.isSleeping() && !player.onClimbable();
        boolean key = Compat.parachuteKeyDown(player);
        state.heldTicks = fitted && airborne && key ? state.heldTicks + 1 : 0;
        boolean thrust = false;
        if (fitted && state.heldTicks > settings.startDelayTicks()) {
            int fuel = fuel(chest) - state.burnt;
            if (fuel <= 0) {
                flush(chest, state);
                int cellsLeft = takeCell(player);
                if (cellsLeft >= 0) {
                    fuel = settings.ticksPerCell();
                    setFuel(chest, fuel);
                    Compat.playSound(player, "minecraft:item.bottle.empty", 0.8f, 0.8f);
                    Compat.actionBar(player, Component.literal("Loaded a fuel cell (" + cellsLeft
                            + (cellsLeft == 1 ? " cell" : " cells") + " left)"));
                }
            }
            if (fuel > 0) {
                thrust = true;
                state.toldEmpty = false;
            } else if (!state.toldEmpty) {
                state.toldEmpty = true;
                Compat.playSound(player, "minecraft:block.fire.extinguish", 0.7f, 1.2f);
                Compat.actionBar(player, Component.literal("Jetpack out of fuel"));
            }
        }
        if (thrust) {
            state.burnt++;
            state.sinceThrust = 0;
            fly(player, state, settings);
            if (state.burnt >= 20) {
                flush(chest, state);
            }
        } else {
            flush(chest, state);
            state.last = null;
            if (state.sinceThrust < Integer.MAX_VALUE) {
                state.sinceThrust++;
            }
            // Ran dry with the jump key still held in mid-air: open the chestplate's parachute.
            if (state.thrustLastTick && fitted && airborne && key && fuel(chest) <= 0 && settings.parachuteOnEmpty()
                    && Parachute.forceOpen(player, config)) {
                state.sinceThrust = Integer.MAX_VALUE;
            }
        }
        state.thrustLastTick = thrust;
        if (!fitted && state.sinceThrust == Integer.MAX_VALUE) {
            states.remove(id);
        }
    }

    private static void fly(ServerPlayer player, State state, JetpackSettings settings) {
        double[] here = {player.getX(), player.getY(), player.getZ()};
        double[] last = state.last;
        state.last = here;
        Vec3 motion = player.getDeltaMovement();
        // The player's own client moves them, so go by how far they really moved last tick.
        double mx = last == null ? motion.x : here[0] - last[0];
        double my = last == null ? motion.y : here[1] - last[1];
        double mz = last == null ? motion.z : here[2] - last[2];
        double vy = JetpackRules.climb(my, settings.acceleration(), settings.climbSpeed());
        double vx;
        double vz;
        int[] keys = Compat.moveKeys(player);
        double speed = settings.flyingSpeed();
        if (keys != null) {
            double[] next = JetpackRules.steer(mx, mz, player.getYRot(), keys[0], keys[1], speed);
            vx = next[0];
            vz = next[1];
        } else {
            // 1.21.1: the client steers with its normal air control; keep its momentum, capped.
            vx = mx * 0.95;
            vz = mz * 0.95;
            double flat = Math.sqrt(vx * vx + vz * vz);
            if (flat > speed && flat > 0) {
                vx *= speed / flat;
                vz *= speed / flat;
            }
        }
        Compat.setVelocity(player, vx, vy, vz);
        player.fallDistance = 0;
        // Holding still in the air would look like flying to the server's check; this is a jetpack.
        ((ServerGamePacketListenerImplAccessor) player.connection).gadgetsatchel$setAboveGroundTickCount(0);
        if (state.burnt % 2 == 0) {
            double yaw = Math.toRadians(player.getYRot());
            // Just behind the player's back.
            Compat.jetParticle(Compat.serverLevel(player), here[0] + Math.sin(yaw) * 0.35, here[1] + 0.7,
                    here[2] - Math.cos(yaw) * 0.35);
        }
        if (state.burnt % 10 == 1) {
            Compat.playSound(player, "minecraft:block.fire.ambient", 0.7f, 1.6f);
        }
    }

    /** Writes the burnt fuel to the chestplate. */
    private static void flush(ItemStack chest, State state) {
        if (state.burnt > 0 && has(chest)) {
            setFuel(chest, fuel(chest) - state.burnt);
        }
        state.burnt = 0;
    }

    /** Uses up one fuel cell from the inventory; returns how many are left, or -1 if there were none. */
    private static int takeCell(ServerPlayer player) {
        int taken = -1;
        int left = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!GadgetItems.is(stack, GadgetKind.FUEL_CELL)) {
                continue;
            }
            if (taken < 0) {
                stack.shrink(1);
                taken = 0;
            }
            left += stack.getCount();
        }
        return taken < 0 ? -1 : left;
    }

    public static void forget(UUID player) {
        states.remove(player);
    }
}
