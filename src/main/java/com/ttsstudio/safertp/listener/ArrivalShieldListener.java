package com.ttsstudio.safertp.listener;

import com.ttsstudio.safertp.SafeRtpPlugin;
import com.ttsstudio.sdk.PluginIdentity;
import com.ttsstudio.sdk.chat.ChatPrefix;
import com.ttsstudio.sdk.compat.FightClock;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldUnloadEvent;

public final class ArrivalShieldListener implements Listener {

    private final SafeRtpPlugin plugin;
    private final PluginIdentity identity;

    public ArrivalShieldListener(SafeRtpPlugin plugin) {
        this.plugin = plugin;
        this.identity = PluginIdentity.of(plugin);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        DamageCause cause = event.getCause();
        if (cause == DamageCause.VOID || cause == DamageCause.SUICIDE || cause.name().equals("KILL")) return;
        if (plugin.getArrivalShield().active(player.getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAttack(EntityDamageByEntityEvent event) {
        Player attacker = FightClock.attacker(event.getDamager());
        if (attacker == null) return;
        if (event.getEntity() == attacker) return;
        if (plugin.getArrivalShield().end(attacker.getUniqueId())) {
            ChatPrefix.send(attacker, identity, plugin.getMessagesConfig()
                .getString("arrival-protection-ended", "<gray>You are no longer protected."));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getArrivalShield().end(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        if (plugin.getLocationCache() != null) plugin.getLocationCache().clear(event.getWorld().getName());
    }
}
