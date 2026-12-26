package com.ttsstudio.safertp.cfg;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class ConfigManager {

    private final JavaPlugin plugin;
    private FileConfiguration cfg;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.cfg = plugin.getConfig();
    }

    public FileConfiguration raw() { return cfg; }

    public String language() { return cfg.getString("language", "en").toLowerCase(java.util.Locale.ROOT); }

    public String defaultWorld() { return cfg.getString("default-world", ""); }

    public com.ttsstudio.safertp.gui.RtpMenu.Settings menu() {
        return com.ttsstudio.safertp.gui.RtpMenu.Settings.from(cfg.getConfigurationSection("menu"));
    }

    public boolean backEnabled()        { return cfg.getBoolean("back.enabled", true); }
    public long    backTtlSeconds()     { return cfg.getLong("back.ttl-seconds", 300L); }
    public long    backCooldownSeconds(){ return cfg.getLong("back.cooldown-seconds", 60L); }

    public double minPlaytimeHours(String world) { return cfg.getDouble("min-playtime-hours." + world, 0); }

    public int    arrivalInvulnerabilitySeconds() { return cfg.getInt("arrival.invulnerability-seconds", 5); }
    public boolean arrivalParticlesEnabled()      { return cfg.getBoolean("arrival.particles.enabled", true); }
    public String  arrivalParticleType()          { return cfg.getString("arrival.particles.type", "END_ROD"); }
    public int     arrivalParticleCount()         { return cfg.getInt("arrival.particles.count", 40); }
    public boolean arrivalSoundEnabled()          { return cfg.getBoolean("arrival.sound.enabled", true); }
    public String  arrivalSoundType()             { return cfg.getString("arrival.sound.type", "ENTITY_ENDERMAN_TELEPORT"); }
    public float   arrivalSoundVolume()           { return (float) cfg.getDouble("arrival.sound.volume", 1.0); }
    public float   arrivalSoundPitch()            { return (float) cfg.getDouble("arrival.sound.pitch", 1.2); }

    public boolean combatBlocks()       { return cfg.getBoolean("combat.ask-plugins", true); }

    public boolean cacheEnabled()         { return cfg.getBoolean("cache.enabled", true); }
    public int     cacheSizePerWorld()    { return cfg.getInt("cache.size-per-world", 6); }
    public int     cacheRefillThreshold() { return cfg.getInt("cache.refill-threshold", 2); }

    public int     cacheTtlMinutes()      { return Math.max(1, cfg.getInt("cache.ttl-minutes", 30)); }

    public java.util.List<String> respect() {
        java.util.List<String> l = cfg.isList("respect") ? cfg.getStringList("respect")
            : java.util.List.of("worldguard", "claimsforge");
        return l.stream().map(x -> x.toLowerCase(java.util.Locale.ROOT)).toList();
    }
    public int     claimsMargin()         { return Math.max(0, cfg.getInt("claims-margin", 2)); }

    public boolean discoveryEnabled()      { return cfg.getBoolean("discovery.enabled", true); }
    public boolean discoverySoundEnabled() { return cfg.getBoolean("discovery.sound.enabled", true); }
    public String  discoverySoundType()    { return cfg.getString("discovery.sound.type", "UI_TOAST_CHALLENGE_COMPLETE"); }
    public float   discoverySoundVolume()  { return (float) cfg.getDouble("discovery.sound.volume", 1.0); }
    public float   discoverySoundPitch()   { return (float) cfg.getDouble("discovery.sound.pitch", 1.0); }
}
