package com.ttsstudio.safertp.listener;

import com.ttsstudio.safertp.SafeRtpPlugin;
import com.ttsstudio.safertp.config.PortalRtpConfig;
import com.ttsstudio.safertp.config.WorldConfig;
import com.ttsstudio.safertp.finder.LocationFinder;
import com.ttsstudio.safertp.finder.NoSafeLocationException;
import com.ttsstudio.safertp.manager.CooldownManager;
import com.ttsstudio.sdk.PluginIdentity;
import com.ttsstudio.sdk.chat.ChatPrefix;
import com.ttsstudio.sdk.compat.PluginLog;
import io.papermc.lib.PaperLib;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Optional;

public final class PortalRtpListener implements Listener {

    public static final String COOLDOWN_KEY = "portal-rtp";
    private static final String BLOCKED_KEY = "portal-rtp-blocked";

    private final SafeRtpPlugin plugin;

    public PortalRtpListener(SafeRtpPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPortal(PlayerPortalEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) return;

        World from = event.getFrom().getWorld();
        if (from == null) return;

        Optional<PortalRtpConfig> portalCfg = plugin.getWorldConfigRegistry().portalRtp(from.getName());
        if (portalCfg.isEmpty()) return;
        PortalRtpConfig redirect = portalCfg.get();

        World target = Bukkit.getWorld(redirect.targetWorld());
        Optional<WorldConfig> worldCfg = plugin.getWorldConfigRegistry().get(redirect.targetWorld());
        if (target == null || worldCfg.isEmpty()) {
            PluginLog.of(plugin).warn(
                "portal-rtp for '{}' targets '{}', which has no worlds.yml entry or isn't loaded.",
                from.getName(), redirect.targetWorld());
            return;
        }

        event.setCancelled(true);

        Player player = event.getPlayer();
        PluginIdentity identity = PluginIdentity.of(plugin);
        CooldownManager cooldowns = plugin.getCooldownManager();

        if (!player.hasPermission("safertp.bypass.cooldown")
                && cooldowns.isOnCooldown(player.getUniqueId(), COOLDOWN_KEY)) {
            long remaining = cooldowns.getRemainingSeconds(player.getUniqueId(), COOLDOWN_KEY);
            ChatPrefix.send(player, identity,
                msg("portal-rtp-cooldown").replace("<seconds>", String.valueOf(remaining)));
            return;
        }

        com.ttsstudio.safertp.command.RtpCommand rtp = plugin.getRtpCommand();
        if (cooldowns.isOnCooldown(player.getUniqueId(), BLOCKED_KEY)) return;
        if (rtp.playtimeBlocked(player, target)) {
            cooldowns.setCooldown(player.getUniqueId(), BLOCKED_KEY, 3);
            player.setVelocity(player.getLocation().getDirection().setY(0).multiply(-0.8).setY(0.35));
            return;
        }
        if (plugin.getTrips().open(player.getUniqueId())) return;

        ChatPrefix.send(player, identity, msg("portal-rtp-searching"));
        plugin.getTrips().begin(player, 0, trip ->
            LocationFinder.findSafe(target, worldCfg.get(), plugin.getRegionGuard())
                .thenAccept(loc -> {
                    if (!trip.depart()) return;
                    Location origin = player.getLocation();
                    PaperLib.teleportAsync(player, loc, PlayerTeleportEvent.TeleportCause.NETHER_PORTAL)
                        .thenAccept(success -> {
                            if (!success) return;
                            if (plugin.getConfigManager().backEnabled()) {
                                plugin.getWayBack().save(player.getUniqueId(), origin);
                            }
                            if (!player.hasPermission("safertp.bypass.cooldown") && redirect.cooldownSeconds() > 0) {
                                cooldowns.setCooldown(player.getUniqueId(), COOLDOWN_KEY, redirect.cooldownSeconds());
                            }
                            rtp.applyArrivalEffects(player, loc);
                            ChatPrefix.send(player, identity,
                                msg("portal-rtp-success")
                                    .replace("<x>", String.valueOf(loc.getBlockX()))
                                    .replace("<y>", String.valueOf(loc.getBlockY()))
                                    .replace("<z>", String.valueOf(loc.getBlockZ())));
                        });
                })
                .whenComplete((done, ex) -> {
                    trip.close();
                    if (ex == null) return;
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    if (cause instanceof NoSafeLocationException) {
                        ChatPrefix.send(player, identity, msg("portal-rtp-no-safe-location"));
                    } else {
                        PluginLog.of(plugin).error("portal-rtp search error", ex);
                    }
                }));
    }

    private String msg(String key) {
        return plugin.getMessagesConfig().getString(key, "<red>Missing: " + key);
    }
}
