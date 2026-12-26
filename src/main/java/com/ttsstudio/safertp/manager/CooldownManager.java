package com.ttsstudio.safertp.manager;

import com.ttsstudio.sdk.travel.Until;
import org.bukkit.entity.Player;

import java.util.UUID;

public class CooldownManager {

    private static final String DEFAULT_KEY = "rtp";

    private final Until<String> cooldowns = new Until<>();

    public void setCooldown(UUID uuid, long seconds) {
        setCooldown(uuid, DEFAULT_KEY, seconds);
    }

    public long getRemaining(UUID uuid) {
        return getRemainingSeconds(uuid, DEFAULT_KEY);
    }

    public boolean isOnCooldown(UUID uuid) {
        return isOnCooldown(uuid, DEFAULT_KEY);
    }

    public void clearCooldown(UUID uuid) {
        clearCooldown(uuid, DEFAULT_KEY);
    }

    public void setCooldown(UUID uuid, String key, long seconds) {
        cooldowns.grant(composite(uuid, key), seconds * 1000L);
    }

    public long getRemainingSeconds(UUID uuid, String key) {
        return cooldowns.secondsLeft(composite(uuid, key));
    }

    public boolean isOnCooldown(UUID uuid, String key) {
        return getRemainingSeconds(uuid, key) > 0;
    }

    public void clearCooldown(UUID uuid, String key) {
        cooldowns.end(composite(uuid, key));
    }

    private static String composite(UUID uuid, String key) {
        return uuid + ":" + key;
    }

    public int resolvePlayerCooldown(Player player, int defaultCooldown) {
        if (player.hasPermission("safertp.bypass.cooldown")) return 0;
        int best = defaultCooldown;
        for (var perm : player.getEffectivePermissions()) {
            String name = perm.getPermission();
            if (name.startsWith("safertp.cooldown.") && perm.getValue()) {
                try {
                    int val = Integer.parseInt(name.substring("safertp.cooldown.".length()));
                    if (val < best) best = val;
                } catch (NumberFormatException ignored) {}
            }
        }
        return best;
    }
}
