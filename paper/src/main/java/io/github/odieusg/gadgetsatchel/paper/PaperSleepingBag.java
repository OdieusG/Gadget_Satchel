package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import io.github.odieusg.gadgetsatchel.core.SleepingBagSettings;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.Statistic;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The sleeping bag on Paper. Placing, picking up and the look are the same as the mod. Paper
 * can't put a player to sleep without a bed block, so here the player lies on the bag (others
 * see them lying down) and the plugin skips the night itself when enough players are asleep in
 * beds or bags (the playersSleepingPercentage game rule). Sneak to get up.
 */
final class PaperSleepingBag implements Listener {
    static final String BAG_TAG = GadgetSatchel.MOD_ID + ".bag";
    static final String DISPLAY_TAG = GadgetSatchel.MOD_ID + ".bag_display";
    static final String COLOR_TAG = GadgetSatchel.MOD_ID + ".bag_color_";
    private static final int ASLEEP_TICKS = 100;

    private final ConfigManager config;
    private final Map<UUID, Rest> resting = new HashMap<>();
    private final Map<UUID, Long> lastAttack = new HashMap<>();
    private long ticks;

    private static final class Rest {
        UUID bag;
        Location spot;
        long since;
    }

    PaperSleepingBag(ConfigManager config) {
        this.config = config;
    }

    ItemStack craft(String recipe, ItemStack[] matrix) {
        if (!recipe.startsWith("sleeping_bag_")) {
            return null;
        }
        SleepingBagSettings settings = new SleepingBagSettings(config);
        int color = GadgetKind.colorIndex(recipe.substring("sleeping_bag_".length()));
        return settings.enabled() && settings.recipe() && color >= 0
                ? PaperItems.create(GadgetKind.SLEEPING_BAG, color) : new ItemStack(Material.AIR);
    }

    // ---------- placing ----------

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlace(PlayerInteractEvent event) {
        ItemStack stack = event.getItem();
        if (!PaperItems.is(stack, GadgetKind.SLEEPING_BAG)) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK && event.getAction() != Action.RIGHT_CLICK_AIR) {
            return;
        }
        event.setCancelled(true);
        Block clicked = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || clicked == null || event.getBlockFace() != BlockFace.UP) {
            return;
        }
        SleepingBagSettings settings = new SleepingBagSettings(config);
        Player player = event.getPlayer();
        if (!settings.enabled()) {
            return;
        }
        BlockFace facing = player.getFacing();
        Block foot = clicked.getRelative(BlockFace.UP);
        Block head = foot.getRelative(facing);
        if (!free(foot) || !free(head)) {
            player.sendActionBar(Component.text("There isn't room to lay the sleeping bag here."));
            return;
        }
        World world = player.getWorld();
        Location center = foot.getLocation().add(0.5 + facing.getModX() * 0.5, 0, 0.5 + facing.getModZ() * 0.5);
        for (Entity nearby : world.getNearbyEntities(center, 1, 1, 1)) {
            if (nearby.getScoreboardTags().contains(BAG_TAG)) {
                player.sendActionBar(Component.text("There's already a sleeping bag here."));
                return;
            }
        }
        int color = PaperItems.getInt(stack, PaperItems.COLOR, 0);
        float yaw = yaw(facing);
        center.setYaw(yaw);
        world.spawn(center, Interaction.class, box -> {
            box.addScoreboardTag(BAG_TAG);
            box.addScoreboardTag(COLOR_TAG + color);
            box.setInteractionWidth(1.0f);
            box.setInteractionHeight(1.0f);
        });
        ItemStack look = new ItemStack(Material.PAPER);
        PaperItems.edit(look, meta -> meta.setCustomModelData(GadgetKind.PLACED_BAG_MODEL + color));
        Location above = center.clone().add(0, 1, 0);
        world.spawn(above, ItemDisplay.class, display -> {
            display.setItemStack(look);
            display.addScoreboardTag(DISPLAY_TAG);
            display.setRotation(yaw, 0);
        });
        world.playSound(center, Sound.BLOCK_WOOL_PLACE, 1.0f, 0.9f);
        if (player.getGameMode() != GameMode.CREATIVE) {
            stack.setAmount(stack.getAmount() - 1);
        }
    }

    private static float yaw(BlockFace facing) {
        return switch (facing) {
            case SOUTH -> 0f;
            case WEST -> 90f;
            case NORTH -> 180f;
            default -> 270f;
        };
    }

    private static boolean free(Block block) {
        return block.isReplaceable() && !block.isLiquid() && block.getRelative(BlockFace.DOWN).getType().isSolid();
    }

    static boolean isBag(Entity entity) {
        return entity instanceof Interaction && entity.getScoreboardTags().contains(BAG_TAG);
    }

    private static int color(Entity bag) {
        for (String tag : bag.getScoreboardTags()) {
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

    // ---------- picking up ----------

    private void pickUp(Interaction bag, Player player) {
        World world = bag.getWorld();
        for (Entity display : world.getNearbyEntities(bag.getLocation().add(0, 1, 0), 0.3, 0.3, 0.3)) {
            if (display.getScoreboardTags().contains(DISPLAY_TAG)) {
                display.remove();
            }
        }
        for (Iterator<Map.Entry<UUID, Rest>> it = resting.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Rest> entry = it.next();
            if (entry.getValue().bag.equals(bag.getUniqueId())) {
                Player sleeper = org.bukkit.Bukkit.getPlayer(entry.getKey());
                it.remove();
                if (sleeper != null) {
                    standUp(sleeper);
                }
            }
        }
        Location at = bag.getLocation().add(0, 0.3, 0);
        int color = color(bag);
        bag.remove();
        world.playSound(at, Sound.BLOCK_WOOL_BREAK, 1.0f, 1.0f);
        if (player.getGameMode() != GameMode.CREATIVE) {
            world.dropItemNaturally(at, PaperItems.create(GadgetKind.SLEEPING_BAG, color));
        }
    }

    // ---------- resting ----------

    @EventHandler(priority = EventPriority.HIGH)
    public void onUseBag(PlayerInteractEntityEvent event) {
        if (!isBag(event.getRightClicked())) {
            return;
        }
        event.setCancelled(true);
        SleepingBagSettings settings = new SleepingBagSettings(config);
        Player player = event.getPlayer();
        Entity bag = event.getRightClicked();
        if (!settings.enabled() || resting.containsKey(player.getUniqueId()) || player.isSleeping()) {
            return;
        }
        World world = player.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL) {
            player.sendActionBar(Component.text("You can't sleep here, but the bag is safe."));
            return;
        }
        long time = world.getTime();
        boolean night = time >= 12542 && time <= 23459;
        if (!night && !world.isThundering()) {
            player.sendActionBar(Component.translatable("block.minecraft.bed.no_sleep"));
            return;
        }
        for (Rest rest : resting.values()) {
            if (rest.bag.equals(bag.getUniqueId())) {
                player.sendActionBar(Component.translatable("block.minecraft.bed.occupied"));
                return;
            }
        }
        if (settings.monstersBlockSleep() && player.getGameMode() != GameMode.CREATIVE) {
            for (Entity nearby : world.getNearbyEntities(bag.getLocation(), 8, 5, 8)) {
                if (nearby instanceof Monster) {
                    player.sendActionBar(Component.translatable("block.minecraft.bed.not_safe"));
                    return;
                }
            }
        }
        Rest rest = new Rest();
        rest.bag = bag.getUniqueId();
        rest.spot = bag.getLocation().clone().add(0, 0.1, 0);
        rest.spot.setYaw(player.getLocation().getYaw());
        rest.since = ticks;
        resting.put(player.getUniqueId(), rest);
        player.teleport(rest.spot);
        player.setPose(Pose.SLEEPING, true);
        if (settings.resetPhantomTimer()) {
            player.setStatistic(Statistic.TIME_SINCE_REST, 0);
        }
        player.sendActionBar(Component.text("Resting in the sleeping bag. Sneak to get up."));
    }

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent event) {
        if (event.isSneaking() && resting.remove(event.getPlayer().getUniqueId()) != null) {
            standUp(event.getPlayer());
        }
    }

    private static void standUp(Player player) {
        player.setPose(Pose.STANDING, false);
    }

    void tickAll(Iterable<? extends Player> players) {
        ticks++;
        // Hits on bags: Interaction keeps its last attack; pick the bag up when a new one shows.
        for (Player player : players) {
            for (Entity nearby : player.getNearbyEntities(6, 6, 6)) {
                if (nearby instanceof Interaction bag && isBag(bag) && bag.getLastAttack() != null) {
                    long when = bag.getLastAttack().getTimestamp();
                    Long seen = lastAttack.put(bag.getUniqueId(), when);
                    if (seen == null || seen != when) {
                        Player attacker = bag.getLastAttack().getPlayer() instanceof Player p ? p : player;
                        if (seen != null || ticks > 2) {
                            pickUp(bag, attacker);
                        }
                    }
                }
            }
        }
        // Resting players: keep them lying on the bag; get up if they leave it.
        List<UUID> done = new ArrayList<>();
        for (Map.Entry<UUID, Rest> entry : resting.entrySet()) {
            Player player = org.bukkit.Bukkit.getPlayer(entry.getKey());
            Rest rest = entry.getValue();
            Entity bag = player == null ? null : org.bukkit.Bukkit.getEntity(rest.bag);
            if (player == null || bag == null || !bag.isValid() || player.getWorld() != rest.spot.getWorld()
                    || player.getLocation().distanceSquared(rest.spot) > 1.0) {
                done.add(entry.getKey());
                if (player != null) {
                    standUp(player);
                }
            }
        }
        done.forEach(resting::remove);
        skipNight();
    }

    private void skipNight() {
        if (resting.isEmpty()) {
            return;
        }
        Map<World, List<Player>> byWorld = new HashMap<>();
        for (UUID id : resting.keySet()) {
            Player player = org.bukkit.Bukkit.getPlayer(id);
            if (player != null) {
                byWorld.computeIfAbsent(player.getWorld(), w -> new ArrayList<>()).add(player);
            }
        }
        for (Map.Entry<World, List<Player>> entry : byWorld.entrySet()) {
            World world = entry.getKey();
            int total = 0;
            int asleep = 0;
            for (Player player : world.getPlayers()) {
                if (player.getGameMode() == GameMode.SPECTATOR || player.isSleepingIgnored()) {
                    continue;
                }
                total++;
                Rest rest = resting.get(player.getUniqueId());
                if ((rest != null && ticks - rest.since >= ASLEEP_TICKS)
                        || (player.isSleeping() && player.getSleepTicks() >= ASLEEP_TICKS)) {
                    asleep++;
                }
            }
            Integer percent = world.getGameRuleValue(GameRule.PLAYERS_SLEEPING_PERCENTAGE);
            int required = Math.max(1, (int) Math.ceil(total * (percent == null ? 100 : percent) / 100.0));
            long time = world.getTime();
            boolean night = time >= 12542 && time <= 23459;
            if (asleep >= required && (night || world.isThundering())) {
                world.setTime(time + (24000 - time % 24000) % 24000);
                world.setStorm(false);
                world.setThundering(false);
                for (Player player : entry.getValue()) {
                    resting.remove(player.getUniqueId());
                    standUp(player);
                }
            } else if (ticks % 20 == 0) {
                for (Player player : entry.getValue()) {
                    player.sendActionBar(Component.text(asleep + "/" + required + " players sleeping. Sneak to get up."));
                }
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        resting.remove(event.getPlayer().getUniqueId());
    }
}
