package io.github.odieusg.gadgetsatchel.item;

import io.github.odieusg.gadgetsatchel.GadgetSatchelRuntime;
import io.github.odieusg.gadgetsatchel.bag.SleepingBag;
import io.github.odieusg.gadgetsatchel.compass.NetherCompass;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.hook.GrapplingHook;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;

/** Right-click handling for our items. True means we handled it (vanilla does nothing). */
public final class ItemUse {
    private ItemUse() {
    }

    public static boolean use(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        GadgetKind kind = GadgetItems.kind(stack);
        if (kind == null || GadgetSatchelRuntime.config() == null) {
            return false;
        }
        return switch (kind) {
            case GRAPPLING_HOOK -> GrapplingHook.use(player, hand, stack, GadgetSatchelRuntime.config());
            // The base items do nothing useful on their own; keep it that way.
            case NETHER_COMPASS -> NetherCompass.use(player, stack, GadgetSatchelRuntime.config());
            case PARACHUTE, ORE_DETECTOR, SLEEPING_BAG, JETPACK, FUEL_CELL, FIREBALL_DEFLECTOR, PET_UNIT, CREATURE_CATCHER -> true;
        };
    }

    public static boolean useOn(ServerPlayer player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
        GadgetKind kind = GadgetItems.kind(stack);
        if (kind == null || GadgetSatchelRuntime.config() == null) {
            return false;
        }
        return switch (kind) {
            case SLEEPING_BAG -> SleepingBag.place(player, hand, stack, hit, GadgetSatchelRuntime.config());
            // The hook throws from the air handler (the client sends that next).
            case GRAPPLING_HOOK -> false;
            case NETHER_COMPASS -> NetherCompass.useOn(player, hit.getBlockPos());
            case PET_UNIT -> io.github.odieusg.gadgetsatchel.pet.PetUnit.release(player, stack, hit, GadgetSatchelRuntime.config());
            case CREATURE_CATCHER -> io.github.odieusg.gadgetsatchel.pet.CreatureCatcher.release(player, stack, hit, GadgetSatchelRuntime.config());
            case PARACHUTE, ORE_DETECTOR, JETPACK, FUEL_CELL, FIREBALL_DEFLECTOR -> false;
        };
    }
}
