package io.github.odieusg.gadgetsatchel.paper;

import io.github.odieusg.gadgetsatchel.core.ConfigManager;
import io.github.odieusg.gadgetsatchel.core.GadgetKind;
import io.github.odieusg.gadgetsatchel.core.GadgetSatchel;
import io.github.odieusg.gadgetsatchel.core.ParachuteRules;
import io.github.odieusg.gadgetsatchel.core.ParachuteSettings;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** The parachute on Paper. Same rules as the mod: see Parachute in the shared code. */
final class PaperParachute implements Listener {
    static final NamespacedKey USES = PaperItems.key("parachute_uses");
    static final NamespacedKey RETURN = PaperItems.key("return_parachute");
    static final String TAG_AUTO_OFF = GadgetSatchel.MOD_ID + ".parachute_auto_off";
    static final String TAG_AUTO_ON = GadgetSatchel.MOD_ID + ".parachute_auto_on";

    private final ConfigManager config;
    private final Set<UUID> open = new HashSet<>();
    private final Map<UUID, Boolean> keyWasDown = new HashMap<>();
    /** Where each falling player was last tick, to measure how fast they really fall. */
    private final Map<UUID, double[]> lastPosition = new HashMap<>();

    PaperParachute(ConfigManager config) {
        this.config = config;
    }

    static boolean isChestplate(ItemStack stack) {
        return stack != null && !PaperItems.ours(stack) && stack.getType().name().endsWith("_CHESTPLATE");
    }

    static int uses(ItemStack stack) {
        return PaperItems.getInt(stack, USES, 0);
    }

    static ItemStack fit(ItemStack chestplate, int uses) {
        ItemStack result = chestplate.clone();
        result.setAmount(1);
        PaperItems.edit(result, meta -> {
            meta.getPersistentDataContainer().set(USES, PersistentDataType.INTEGER, uses);
            meta.itemName(Component.translatable(chestplate.getType().translationKey())
                    .append(Component.text(ParachuteSettings.NAME_SUFFIX)));
            PaperItems.setLoreLine(meta, ParachuteSettings.USES_LINE_PREFIX, PaperItems.line(ParachuteSettings.usesLine(uses)));
        });
        return result;
    }

    static void setUses(ItemStack stack, int uses) {
        PaperItems.edit(stack, meta -> {
            if (uses > 0) {
                meta.getPersistentDataContainer().set(USES, PersistentDataType.INTEGER, uses);
                PaperItems.setLoreLine(meta, ParachuteSettings.USES_LINE_PREFIX, PaperItems.line(ParachuteSettings.usesLine(uses)));
            } else {
                meta.getPersistentDataContainer().remove(USES);
                PaperItems.setLoreLine(meta, ParachuteSettings.USES_LINE_PREFIX, null);
                meta.itemName(null);
            }
        });
    }

    ItemStack anvil(ItemStack left, ItemStack right) {
        ParachuteSettings settings = new ParachuteSettings(config);
        if (!settings.enabled() || !PaperItems.is(right, GadgetKind.PARACHUTE) || left == null) {
            return null;
        }
        boolean has = uses(left) > 0;
        if (!has && !isChestplate(left)) {
            return null;
        }
        if (has && uses(left) >= settings.uses()) {
            return null;
        }
        return fit(left, settings.uses());
    }

    ItemStack grindstone(ItemStack top, ItemStack bottom) {
        if (!new ParachuteSettings(config).grindstoneRemoval()) {
            return null;
        }
        boolean topEmpty = top == null || top.getType().isAir();
        boolean bottomEmpty = bottom == null || bottom.getType().isAir();
        ItemStack only = topEmpty == bottomEmpty ? null : topEmpty ? bottom : top;
        if (only == null || uses(only) <= 0) {
            return null;
        }
        ItemStack plain = only.clone();
        setUses(plain, 0);
        PaperItems.edit(plain, meta -> meta.getPersistentDataContainer().set(RETURN, PersistentDataType.BYTE, (byte) 1));
        return plain;
    }

    boolean autoOpen(Player player, ParachuteSettings settings) {
        if (player.getScoreboardTags().contains(TAG_AUTO_OFF)) {
            return false;
        }
        if (player.getScoreboardTags().contains(TAG_AUTO_ON)) {
            return true;
        }
        return settings.autoOpenDefault();
    }

    static void setAutoOpen(Player player, boolean on) {
        player.removeScoreboardTag(on ? TAG_AUTO_OFF : TAG_AUTO_ON);
        player.addScoreboardTag(on ? TAG_AUTO_ON : TAG_AUTO_OFF);
    }

    void tick(Player player) {
        returnParachutes(player);
        ParachuteSettings settings = new ParachuteSettings(config);
        UUID id = player.getUniqueId();
        boolean keyDown = PaperInput.jump(player);
        boolean wasDown = keyWasDown.getOrDefault(id, keyDown);
        keyWasDown.put(id, keyDown);
        ItemStack chest = player.getInventory().getChestplate();
        int uses = uses(chest);
        boolean isOpen = open.contains(id);
        if (!settings.enabled() || uses <= 0 || player.getGameMode() == org.bukkit.GameMode.SPECTATOR || player.isDead()) {
            open.remove(id);
            lastPosition.remove(id);
            return;
        }
        boolean flying = player.isFlying() || player.isGliding() || player.isInsideVehicle() || player.isClimbing()
                || player.isSleeping();
        @SuppressWarnings("deprecation")
        boolean onGround = player.isOnGround();
        ParachuteRules.Situation now = new ParachuteRules.Situation(!onGround, player.isInWater() || player.isInLava(),
                flying, player.getFallDistance(), player.getVelocity().getY(), keyDown, wasDown, autoOpen(player, settings));
        switch (ParachuteRules.decide(isOpen, now, settings)) {
            case OPEN_AUTO, OPEN_MANUAL -> {
                open.add(id);
                player.setFallDistance(0);
                player.getWorld().playSound(player.getLocation(), Sound.BLOCK_WOOL_PLACE, 1.0f, 0.7f);
                player.sendActionBar(Component.text("Parachute open (" + uses + (uses == 1 ? " use" : " uses") + " left)"));
                floating(player, settings);
            }
            case CLOSE -> {
                open.remove(id);
                int left = uses - 1;
                setUses(chest, left);
                player.getInventory().setChestplate(chest);
                player.sendActionBar(Component.text(left > 0
                        ? "Parachute packed away (" + left + (left == 1 ? " use" : " uses") + " left)"
                        : "Your parachute is worn out"));
            }
            case NONE -> {
                if (isOpen) {
                    floating(player, settings);
                }
            }
        }
        if (!open.contains(id)) {
            lastPosition.remove(id);
        }
    }

    private void floating(Player player, ParachuteSettings settings) {
        player.setFallDistance(0);
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 10, 0, false, false, false));
        Vector motion = player.getVelocity();
        double vx = motion.getX();
        double vy = motion.getY();
        double vz = motion.getZ();
        boolean push = false;
        org.bukkit.Location at = player.getLocation();
        double[] here = {at.getX(), at.getY(), at.getZ()};
        double[] last = lastPosition.put(player.getUniqueId(), here);
        double steer = settings.steeringSpeed();
        if (steer > 0 && PaperInput.forward(player)) {
            double[] next = ParachuteRules.steer(motion.getX(), motion.getZ(), at.getYaw(), steer);
            vx = next[0];
            vz = next[1];
            push = true;
        }
        if (last != null && here[1] - last[1] < -0.02) {
            // A slow, steady descent can look like hovering to the server's "floating too long" check;
            // the player really is coming down, so clear that counter.
            PaperFloating.reset(player);
        }
        if (last != null) {
            // The player's own client moves them, so measure the real fall from their position.
            double braked = ParachuteRules.brake(here[1] - last[1], settings.fallSpeed());
            if (!Double.isNaN(braked)) {
                if (!push) {
                    vx = here[0] - last[0];
                    vz = here[2] - last[2];
                }
                vy = braked;
                push = true;
            }
        }
        if (push) {
            player.setVelocity(new Vector(vx, vy, vz));
        }
    }

    private void returnParachutes(Player player) {
        int found = clearMarker(player, player.getItemOnCursor(), true);
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int slot = 0; slot < contents.length; slot++) {
            if (contents[slot] != null && contents[slot].hasItemMeta()
                    && contents[slot].getItemMeta().getPersistentDataContainer().has(RETURN, PersistentDataType.BYTE)) {
                ItemStack copy = contents[slot].clone();
                PaperItems.edit(copy, meta -> meta.getPersistentDataContainer().remove(RETURN));
                player.getInventory().setItem(slot, copy);
                found++;
            }
        }
        for (int i = 0; i < found; i++) {
            for (ItemStack left : player.getInventory().addItem(PaperItems.create(GadgetKind.PARACHUTE, 0)).values()) {
                player.getWorld().dropItem(player.getLocation(), left);
            }
        }
    }

    private int clearMarker(Player player, ItemStack cursor, boolean isCursor) {
        if (cursor == null || !cursor.hasItemMeta()
                || !cursor.getItemMeta().getPersistentDataContainer().has(RETURN, PersistentDataType.BYTE)) {
            return 0;
        }
        ItemStack copy = cursor.clone();
        PaperItems.edit(copy, meta -> meta.getPersistentDataContainer().remove(RETURN));
        player.setItemOnCursor(copy);
        return 1;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        open.remove(event.getPlayer().getUniqueId());
        keyWasDown.remove(event.getPlayer().getUniqueId());
        lastPosition.remove(event.getPlayer().getUniqueId());
    }

    PaperEntrypoint.PaperSubcommand command() {
        return new PaperEntrypoint.PaperSubcommand() {
            public String name() {
                return "parachute";
            }

            public boolean everyone() {
                return true;
            }

            public void run(org.bukkit.command.CommandSender sender, String[] arguments) {
                // "/execute as <player> run ..." arrives as a proxied sender; use the player it stands for.
                org.bukkit.command.CommandSender who = sender instanceof org.bukkit.command.ProxiedCommandSender proxied
                        ? proxied.getCallee() : sender;
                if (!(who instanceof Player player)) {
                    sender.sendMessage(Component.text("Only players have parachutes."));
                    return;
                }
                if (arguments.length == 2 && arguments[0].equalsIgnoreCase("auto")
                        && (arguments[1].equalsIgnoreCase("on") || arguments[1].equalsIgnoreCase("off"))) {
                    boolean on = arguments[1].equalsIgnoreCase("on");
                    setAutoOpen(player, on);
                    sender.sendMessage(Component.text("Parachute auto-open is " + (on ? "on" : "off") + " for you."
                            + (on ? "" : " Jump while falling to open it yourself.")));
                    return;
                }
                sender.sendMessage(Component.text("Usage: /" + GadgetSatchel.MOD_ID + " parachute auto <on|off>"));
            }

            public List<String> complete(org.bukkit.command.CommandSender sender, String[] arguments) {
                if (arguments.length == 1) {
                    return PaperEntrypoint.filter(List.of("auto"), arguments[0]);
                }
                if (arguments.length == 2) {
                    return PaperEntrypoint.filter(List.of("on", "off"), arguments[1]);
                }
                return List.of();
            }
        };
    }
}
