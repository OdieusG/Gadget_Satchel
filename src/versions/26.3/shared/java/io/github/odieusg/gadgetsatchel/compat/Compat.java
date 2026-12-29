package io.github.odieusg.gadgetsatchel.compat;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Prediction;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/** Small API differences between Minecraft versions (Minecraft 26.3). */
public final class Compat {
    private static final DustParticleOptions ROPE = new DustParticleOptions(0x8C6B3D, 0.6f);

    private Compat() {
    }

    // ---------- commands ----------

    public static boolean isOperator(ServerPlayer player) {
        return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    public static ArgumentType<Integer> intArg(int min) {
        return IntegerArgumentType.integer(min);
    }

    public static ArgumentType<Integer> intArg(int min, int max) {
        return IntegerArgumentType.integer(min, max);
    }

    /** Who may use the operator-only /gadgetsatchel commands (permission level 2, like vanilla). */
    public static Predicate<CommandSourceStack> operatorRequirement() {
        return Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER));
    }

    public static boolean isOperator(CommandSourceStack source) {
        return source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    public static ArgumentType<String> greedyString() {
        return StringArgumentType.greedyString();
    }

    // ---------- network ----------

    public static void sendResourcePack(ServerPlayer player, UUID id, String url, String hash, boolean required,
            Optional<Component> prompt) {
        player.connection.send(new ClientboundResourcePackPushPacket(id, url, hash, required, prompt));
    }

    // ---------- tags and ids ----------

    public static int getInt(CompoundTag tag, String key, int fallback) {
        return tag.getIntOr(key, fallback);
    }

    public static long getLong(CompoundTag tag, String key, long fallback) {
        return tag.getLongOr(key, fallback);
    }

    public static String getString(CompoundTag tag, String key, String fallback) {
        return tag.getStringOr(key, fallback);
    }

    /** The compound under {@code key}, or null. */
    public static CompoundTag getCompound(CompoundTag tag, String key) {
        return tag.getCompound(key).orElse(null);
    }

    public static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    public static String itemId(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    public static String blockId(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }

    // ---------- item components ----------

    public static void setModel(ItemStack stack, int model) {
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of((float) model), List.of(), List.of(), List.of()));
    }

    public static void hideExtraTooltip(ItemStack stack) {
        TooltipDisplay display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        stack.set(DataComponents.TOOLTIP_DISPLAY, display.withHidden(DataComponents.FIREWORK_EXPLOSION, true));
    }

    public static void setFireworkColor(ItemStack stack, int color) {
        stack.set(DataComponents.FIREWORK_EXPLOSION, new FireworkExplosion(FireworkExplosion.Shape.SMALL_BALL,
                IntList.of(color & 0xFFFFFF), IntList.of(), false, false));
    }

    public static void showCooldown(ServerPlayer player, ItemStack stack, int ticks) {
        if (ticks > 0) {
            player.getCooldowns().addCooldown(stack, ticks);
        }
    }

    // ---------- players and entities ----------

    public static ServerLevel serverLevel(Entity entity) {
        return (ServerLevel) entity.level();
    }

    /** Key that opens the parachute early: jump. */
    public static boolean parachuteKeyDown(ServerPlayer player) {
        return player.getLastClientInput().jump();
    }

    public static boolean forwardKeyDown(ServerPlayer player) {
        return player.getLastClientInput().forward();
    }

    /** Movement keys as {forward, strafe}, each -1, 0 or 1 (strafe 1 is left). */
    public static int[] moveKeys(ServerPlayer player) {
        var input = player.getLastClientInput();
        return new int[] {(input.forward() ? 1 : 0) - (input.backward() ? 1 : 0),
                (input.left() ? 1 : 0) - (input.right() ? 1 : 0)};
    }

    /** Exhaust flames under a flying jetpack. */
    public static void jetParticle(ServerLevel level, double x, double y, double z) {
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, x, y, z, 2, 0.12, 0.05, 0.12, 0.01);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, x, y, z, 1, 0.12, 0.05, 0.12, 0.01);
    }

    /**
     * The nearest structure {@code id} within {@code regions} placement regions that no map or compass
     * has found yet, or null. Like an explorer map, finding one marks it as found.
     */
    public static net.minecraft.core.BlockPos findStructure(ServerLevel level, String id, net.minecraft.core.BlockPos from, int regions) {
        var holder = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, Identifier.parse(id)));
        if (holder.isEmpty()) {
            return null;
        }
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level,
                net.minecraft.core.HolderSet.direct(holder.get()), from, regions, true);
        return found == null ? null : found.getFirst();
    }

    public static boolean isNether(ServerLevel level) {
        return level.dimension() == net.minecraft.world.level.Level.NETHER;
    }

    /** Points a compass at {@code pos} in {@code level} (null clears it), without needing a lodestone there. */
    public static void pointCompass(ItemStack stack, ServerLevel level, net.minecraft.core.BlockPos pos) {
        if (pos == null) {
            stack.remove(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
            return;
        }
        stack.set(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER,
                new net.minecraft.world.item.component.LodestoneTracker(
                        java.util.Optional.of(net.minecraft.core.GlobalPos.of(level.dimension(), pos)), false));
        stack.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
    }

    public static boolean isLodestone(ServerLevel level, net.minecraft.core.BlockPos pos) {
        return blockId(level.getBlockState(pos)).equals("minecraft:lodestone");
    }

    /** The entity (and anything riding it) as saved data, or null when it can't be saved. */
    public static net.minecraft.nbt.CompoundTag saveEntity(Entity entity) {
        var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                net.minecraft.util.ProblemReporter.DISCARDING, entity.registryAccess());
        return entity.saveAsPassenger(output) ? output.buildResult() : null;
    }

    /** An entity loaded from {@link #saveEntity} data, placed at x, y, z but not yet added to the world. */
    public static Entity loadEntity(ServerLevel level, net.minecraft.nbt.CompoundTag tag, double x, double y, double z, float yaw) {
        return net.minecraft.world.entity.EntityType.loadEntityRecursive(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), tag), level,
                net.minecraft.world.entity.EntitySpawnReason.LOAD, entity -> {
            entity.snapTo(x, y, z, yaw, 0.0f);
            return entity;
        });
    }

    public static void setVelocity(Entity entity, double x, double y, double z) {
        entity.setDeltaMovement(x, y, z);
        entity.syncVelocity = true;
    }

    public static void playSound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    public static void playSound(ServerPlayer player, Holder<SoundEvent> sound, float volume, float pitch) {
        playSound(player, sound.value(), volume, pitch);
    }

    public static void playSound(ServerPlayer player, String id, float volume, float pitch) {
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(id));
        if (sound != null) {
            playSound(player, sound, volume, pitch);
        }
    }

    public static java.util.Set<String> tags(Entity entity) {
        return entity.entityTags();
    }

    /** A message over the hotbar. */
    public static void actionBar(ServerPlayer player, Component message) {
        player.sendOverlayMessage(message);
    }

    public static void dropFrom(ServerPlayer player, ItemStack stack) {
        player.drop(stack, false, Prediction.SERVER_ONLY);
    }

    public static void ropeParticle(ServerLevel level, double x, double y, double z) {
        level.sendParticles(ROPE, x, y, z, 1, 0, 0, 0, 0);
    }

    public static boolean canHurtPlayer(ServerPlayer attacker, Player target) {
        return attacker.canHarmPlayer(target);
    }

    public static void hurtByPlayer(Entity target, ServerPlayer attacker, float amount) {
        target.hurtServer(serverLevel(attacker), attacker.damageSources().playerAttack(attacker), amount);
    }

    public static Display.ItemDisplay spawnItemDisplay(ServerLevel level, Vec3 position, ItemStack stack, String tag) {
        Display.ItemDisplay display = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
        display.setPos(position.x, position.y, position.z);
        display.getSlot(0).set(stack);
        display.addTag(tag);
        level.addFreshEntity(display);
        return display;
    }

    public static Interaction spawnInteraction(ServerLevel level, Vec3 position, String... tags) {
        Interaction box = new Interaction(EntityTypes.INTERACTION, level);
        box.setPos(position.x, position.y, position.z);
        for (String tag : tags) {
            box.addTag(tag);
        }
        level.addFreshEntity(box);
        return box;
    }

    public static List<? extends Entity> taggedEntities(ServerLevel level, String tag) {
        return level.getEntities(EntityTypeTest.forClass(Display.ItemDisplay.class), e -> tags(e).contains(tag));
    }

    public static void dropAt(ServerLevel level, Vec3 position, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, position.x, position.y, position.z, stack);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    // ---------- sleeping ----------

    /** Why a player can't sleep in a bag here right now, or null when they can. Never explodes. */
    public static Component sleepRefusal(ServerLevel level, BlockPos pos) {
        BedRule rule = level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, pos);
        if (rule.canSleep(level)) {
            return null;
        }
        if (!rule.canSetSpawn(level)) {
            return Component.literal("You can't sleep here, but the bag is safe.");
        }
        Component message = rule.asProblem().message();
        return message != null ? message : Component.translatable("block.minecraft.bed.no_sleep");
    }

    public static boolean monstersNearby(ServerLevel level, ServerPlayer player) {
        Vec3 at = player.position();
        return !level.getEntitiesOfClass(Monster.class, new AABB(at.x - 8, at.y - 5, at.z - 8, at.x + 8, at.y + 5, at.z + 8),
                monster -> monster.isPreventingPlayerRest(level, player)).isEmpty();
    }

    /**
     * Sleep without a bed: no spawn point is set. Since 26.3, LivingEntity.startSleeping refuses
     * anything that isn't a bed block, so the sleeping state is set up here directly.
     */
    public static void sleepInBag(ServerPlayer player, BlockPos pos, boolean countsAsRest) {
        if (player.isPassenger()) {
            player.stopRiding();
        }
        player.teleportTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5);
        player.setPose(Pose.SLEEPING);
        player.setSleepingPos(pos);
        player.setDeltaMovement(Vec3.ZERO);
        player.needsSync = true;
        if (countsAsRest) {
            player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        }
        serverLevel(player).updateSleepingPlayerList();
    }

    public static void wake(ServerPlayer player) {
        player.stopSleepInBed(true, true);
        serverLevel(player).updateSleepingPlayerList();
    }

    /** Puts recipes in the player's recipe book (known = true) or takes them out. Unknown ids are skipped. */
    public static void setRecipesKnown(ServerPlayer player, java.util.List<String> ids, boolean known) {
        java.util.List<net.minecraft.world.item.crafting.RecipeHolder<?>> holders = new java.util.ArrayList<>();
        for (String id : ids) {
            serverLevel(player).recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id))).ifPresent(holders::add);
        }
        if (known) {
            player.awardRecipes(holders);
        } else {
            player.resetRecipes(holders);
        }
    }
}
