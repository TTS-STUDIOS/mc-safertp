package com.ttsstudio.safertp.command;

import com.ttsstudio.safertp.SafeRtpPlugin;
import com.ttsstudio.safertp.back.BackLocationStore;
import com.ttsstudio.safertp.config.WorldConfig;
import com.ttsstudio.safertp.config.WorldConfigRegistry;
import com.ttsstudio.safertp.discovery.BiomeDiscoveryTracker;
import com.ttsstudio.safertp.finder.LocationFinder;
import com.ttsstudio.safertp.finder.NoSafeLocationException;
import com.ttsstudio.safertp.integration.VaultHook;
import com.ttsstudio.safertp.integration.WorldGuardHook;
import com.ttsstudio.sdk.PluginIdentity;
import com.ttsstudio.sdk.chat.ChatPrefix;
import com.ttsstudio.sdk.compat.Particles;
import com.ttsstudio.sdk.compat.PluginLog;
import com.ttsstudio.sdk.compat.Sounds;
import com.ttsstudio.sdk.text.Texts;
import io.papermc.lib.PaperLib;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.bukkit.Keyed;

public class RtpCommand implements CommandExecutor {

    private static final String BACK_KEY = "back";

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final SafeRtpPlugin plugin;
    private final PluginIdentity identity;
    /** Players whose search is still running: one search per player at a time. */
    private final Set<UUID> searching = ConcurrentHashMap.newKeySet();

    public RtpCommand(SafeRtpPlugin plugin) {
        this.plugin = plugin;
        this.identity = PluginIdentity.of(plugin);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        // /rtp reload
        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("safertp.admin")) {
                ChatPrefix.send(sender, identity, msg("rtp-no-permission"));
                return true;
            }
            plugin.reload();
            ChatPrefix.send(sender, identity, msg("reload-success"));
            return true;
        }

        // /rtp info
        if (args.length >= 1 && args[0].equalsIgnoreCase("info")) {
            if (!sender.hasPermission("safertp.admin")) {
                ChatPrefix.send(sender, identity, msg("rtp-no-permission"));
                return true;
            }
            sendInfo(sender);
            return true;
        }

        // /rtp back
        if (args.length >= 1 && args[0].equalsIgnoreCase("back")) {
            return handleBack(sender);
        }

        // /rtp other <player>
        if (args.length >= 2 && args[0].equalsIgnoreCase("other")) {
            if (!sender.hasPermission("safertp.admin")) {
                ChatPrefix.send(sender, identity, msg("rtp-no-permission"));
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                ChatPrefix.send(sender, identity,
                    msg("rtp-player-not-found").replace("<player>", args[1]));
                return true;
            }
            doRtp(target, target.getWorld(), true);
            return true;
        }

        // /rtp [world]
        if (!(sender instanceof Player player)) {
            ChatPrefix.send(sender, identity, msg("players-only"));
            return true;
        }
        if (!player.hasPermission("safertp.use")) {
            ChatPrefix.send(player, identity, msg("rtp-no-permission"));
            return true;
        }

        if (args.length == 0 && plugin.getConfigManager().menu().enabled() && openMenu(player)) {
            return true;
        }

        World world = player.getWorld();
        if (args.length == 0) {
            world = resolveDefaultWorld(world);
        }
        if (args.length >= 1) {
            World requested = Bukkit.getWorld(args[0]);
            if (requested == null) {
                ChatPrefix.send(player, identity, msg("rtp-world-disabled"));
                return true;
            }
            world = requested;
        }

        String worldNode = WorldPermission.ensureRegistered(Bukkit.getPluginManager(), world.getName());
        if (!player.hasPermission(worldNode) && !player.hasPermission("safertp.admin")) {
            ChatPrefix.send(player, identity, msg("rtp-world-no-permission"));
            return true;
        }

        doRtp(player, world, false);
        return true;
    }

    /** Cached spots and why spots were thrown away since the last restart (admin). */
    private void sendInfo(CommandSender sender) {
        sender.sendMessage("SafeRTP: spots in cache / discarded since start");
        for (WorldConfig c : plugin.getWorldConfigRegistry().all()) {
            int n = plugin.getLocationCache() == null ? 0 : plugin.getLocationCache().size(c.worldName());
            sender.sendMessage(" " + c.worldName() + ": " + n + " cached");
        }
        var stats = com.ttsstudio.safertp.safety.RtpStats.snapshot();
        if (stats.isEmpty()) sender.sendMessage(" no spot discarded yet");
        stats.forEach((k, v) -> sender.sendMessage(" " + k.replace('|', ' ') + ": " + v));
    }

    /** The destination menu; false when no world can be offered (the plain /rtp runs instead). */
    private boolean openMenu(Player player) {
        var settings = plugin.getConfigManager().menu();
        long wait = player.hasPermission("safertp.bypass.cooldown") ? 0
            : Math.max(0, plugin.getCooldownManager().getRemaining(player.getUniqueId()));
        java.util.List<com.ttsstudio.safertp.gui.RtpMenu.Entry> entries = new java.util.ArrayList<>();
        for (WorldConfig c : plugin.getWorldConfigRegistry().all()) {
            World w = Bukkit.getWorld(c.worldName());
            if (!c.enabled() || w == null) continue;
            String node = WorldPermission.ensureRegistered(Bukkit.getPluginManager(), w.getName());
            if (!player.hasPermission(node) && !player.hasPermission("safertp.admin")) continue;
            entries.add(com.ttsstudio.safertp.gui.RtpMenu.entry(c, worldName(w), settings, wait));
        }
        if (entries.isEmpty()) return false;
        com.ttsstudio.safertp.gui.RtpMenu.open(plugin.guiRouter(), player, settings, entries, msg("menu-title"),
            a -> {
                java.util.Map<String, String> ph = new java.util.HashMap<>();
                for (int i = 1; i + 1 < a.length; i += 2) ph.put(a[i], a[i + 1]);
                return plugin.getMessagesConfig().get(a[0], ph);
            },
            (p, worldName) -> {
                World w = Bukkit.getWorld(worldName);
                if (w == null) {
                    ChatPrefix.send(p, identity, msg("rtp-world-disabled"));
                    return;
                }
                doRtp(p, w, false);
            });
        return true;
    }

    private boolean handleBack(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            ChatPrefix.send(sender, identity, msg("players-only"));
            return true;
        }
        if (!player.hasPermission("safertp.back")) {
            ChatPrefix.send(player, identity, msg("back-no-permission"));
            return true;
        }

        BackLocationStore store = plugin.getBackLocationStore();
        if (store == null) {
            ChatPrefix.send(player, identity, msg("back-no-location"));
            return true;
        }

        long cooldownSeconds = plugin.getConfigManager().backCooldownSeconds();
        if (!player.hasPermission("safertp.back.nocooldown")
                && plugin.getCooldownManager().isOnCooldown(player.getUniqueId(), BACK_KEY)) {
            long left = plugin.getCooldownManager()
                .getRemainingSeconds(player.getUniqueId(), BACK_KEY);
            ChatPrefix.send(player, identity,
                msg("back-on-cooldown").replace("{seconds}", String.valueOf(left)));
            return true;
        }

        Optional<Location> prev = store.get(player.getUniqueId());
        if (prev.isEmpty()) {
            ChatPrefix.send(player, identity, msg("back-no-location"));
            return true;
        }

        PaperLib.teleportAsync(player, prev.get()).thenAccept(success -> {
            if (!success) return;
            store.clear(player.getUniqueId());
            if (!player.hasPermission("safertp.back.nocooldown") && cooldownSeconds > 0) {
                plugin.getCooldownManager()
                    .setCooldown(player.getUniqueId(), BACK_KEY, cooldownSeconds);
            }
            ChatPrefix.send(player, identity, msg("back-success"));
        });
        return true;
    }

    /** Bare /rtp from a world without RTP (a spawn/lobby world) falls back to config default-world. */
    private World resolveDefaultWorld(World current) {
        var cfg = plugin.getWorldConfigRegistry().get(current.getName());
        if (cfg.isPresent() && cfg.get().enabled()) return current;
        String name = plugin.getConfigManager().defaultWorld();
        if (name == null || name.isBlank()) return current;
        World fallback = Bukkit.getWorld(name);
        return fallback != null ? fallback : current;
    }

    private int warmupFor(Player player) {
        WorldConfigRegistry reg = plugin.getWorldConfigRegistry();
        if (!reg.getWarmupSkipWorlds().contains(player.getWorld().getName())) return reg.getWarmupSeconds();
        if (!reg.warmupSkipNeedsPvpOff()) return 0;
        WorldGuardHook wg = plugin.getWorldGuardHook();
        return wg != null && wg.isPvpDenied(player.getLocation()) ? 0 : reg.getWarmupSeconds();
    }

    /** True (and tells the player) when they lack the play time for {@code world}; shared with the portal. */
    public boolean playtimeBlocked(Player player, World world) {
        double missing = PlaytimeGate.missingHours(player.getStatistic(org.bukkit.Statistic.PLAY_ONE_MINUTE),
            plugin.getConfigManager().minPlaytimeHours(world.getName()));
        if (missing > 0 && !player.hasPermission("safertp.bypass.playtime") && !player.hasPermission("safertp.admin")) {
            ChatPrefix.send(player, identity, msg("rtp-playtime-needed")
                .replace("<hours>", PlaytimeGate.format(missing)).replace("<world>", worldName(world)));
            return true;
        }
        return false;
    }

    /** One search per player at a time; false when they already have one running. */
    public boolean beginSearch(UUID id) { return searching.add(id); }

    public void endSearch(UUID id) { searching.remove(id); }

    public boolean isSearching(UUID id) { return searching.contains(id); }

    private void doRtp(Player player, World world, boolean bypassCooldown) {
        var optConfig = plugin.getWorldConfigRegistry().get(world.getName());
        if (optConfig.isEmpty() || !optConfig.get().enabled()) {
            ChatPrefix.send(player, identity, msg("rtp-world-disabled"));
            return;
        }
        WorldConfig config = optConfig.get();
        if (playtimeBlocked(player, world)) return;
        final boolean firstTrip = config.hasFirstTrip() && !hasTravelled(player, world);
        final WorldConfig searchConfig = firstTrip ? config.firstTrip() : config;

        if (searching.contains(player.getUniqueId())) {
            Texts.actionBar(player, MM.deserialize(msg("rtp-searching")));
            return;
        }

        // Cooldown check
        if (!bypassCooldown && !player.hasPermission("safertp.bypass.cooldown")) {
            long remaining = plugin.getCooldownManager().getRemaining(player.getUniqueId());
            if (remaining > 0) {
                ChatPrefix.send(player, identity,
                    msg("rtp-cooldown").replace("<seconds>", String.valueOf(remaining)));
                return;
            }
        }

        // Cost pre-check
        VaultHook vault = plugin.getVaultHook();
        if (config.cost() > 0 && vault != null && !player.hasPermission("safertp.bypass.cost")) {
            if (!vault.has(player, config.cost())) {
                ChatPrefix.send(player, identity,
                    msg("rtp-not-enough-money").replace("<amount>",
                        String.format(java.util.Locale.ROOT, "%.2f", config.cost())));
                return;
            }
        }

        // Warmup → search → teleport
        final World finalWorld = world;
        plugin.getWarmupManager().start(player,
            warmupFor(player), () -> {

                final boolean useCache = !firstTrip && plugin.getLocationCache() != null
                        && plugin.getConfigManager().cacheEnabled();
                if (!searching.add(player.getUniqueId())) {
                    Texts.actionBar(player, MM.deserialize(msg("rtp-searching")));
                    return;
                }
                Texts.actionBar(player, MM.deserialize(msg("rtp-searching")));
                // The cache holds spots of the full radius, so a first trip always searches.
                CompletableFuture<Location> locationFuture = useCache
                    ? fromCache(finalWorld, config)
                    : LocationFinder.findSafe(finalWorld, searchConfig, plugin.getRegionGuard());
                locationFuture.whenComplete((loc, ex) -> searching.remove(player.getUniqueId()));

                locationFuture.thenAccept(loc -> {
                    // Capture pre-teleport location so /rtp back can undo this jump.
                    BackLocationStore store = plugin.getBackLocationStore();
                    if (store != null && plugin.getConfigManager().backEnabled()) {
                        store.capture(player.getUniqueId(), player.getLocation());
                    }

                    // Charge right before the trip, and only go if the money was taken.
                    final boolean charge = config.cost() > 0 && vault != null
                        && !player.hasPermission("safertp.bypass.cost");
                    if (charge && !vault.withdraw(player, config.cost())) {
                        if (store != null) store.clear(player.getUniqueId());
                        ChatPrefix.send(player, identity,
                            msg("rtp-not-enough-money").replace("<amount>",
                                String.format(java.util.Locale.ROOT, "%.2f", config.cost())));
                        return;
                    }

                    PaperLib.teleportAsync(player, loc).thenAccept(success -> {
                        if (!success) {
                            // Roll back the back-capture and the charge if the teleport actually failed.
                            if (store != null) {
                                store.clear(player.getUniqueId());
                            }
                            if (charge) vault.deposit(player, config.cost());
                            return;
                        }

                        if (charge) {
                            ChatPrefix.send(player, identity,
                                msg("rtp-cost").replace("<amount>",
                                    String.format(java.util.Locale.ROOT, "%.2f", config.cost())));
                        }

                        // Apply cooldown
                        if (!bypassCooldown) {
                            int secs = plugin.getCooldownManager().resolvePlayerCooldown(
                                player, plugin.getWorldConfigRegistry().cooldownFor(world.getName()));
                            if (secs > 0) {
                                plugin.getCooldownManager().setCooldown(player.getUniqueId(), secs);
                            }
                        }

                        if (firstTrip) {
                            markTravelled(player, finalWorld);
                            ChatPrefix.send(player, identity, msg("rtp-first-trip")
                                .replace("<max>", String.valueOf(searchConfig.maxRadius())));
                        }

                        // Arrival effects (invulnerability, particles, sound)
                        applyArrivalEffects(player, loc);

                        // Biome discovery notification
                        checkBiomeDiscovery(player, loc);

                        ChatPrefix.send(player, identity,
                            msg("rtp-success")
                                .replace("<world>", worldName(finalWorld))
                                .replace("<x>", String.valueOf(loc.getBlockX()))
                                .replace("<y>", String.valueOf(loc.getBlockY()))
                                .replace("<z>", String.valueOf(loc.getBlockZ())));
                    });
                }).exceptionally(ex -> {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    if (cause instanceof NoSafeLocationException nsl) {
                        warnNoSite(nsl);
                        ChatPrefix.send(player, identity, msg("rtp-no-safe-location"));
                    } else {
                        PluginLog.of(plugin).error("RTP search error", ex);
                    }
                    return null;
                });
            });
    }

    /**
     * The next cached spot, checked again as it comes out (it may be hours old: lava, a claim, a regenerated
     * world); a spot that fails is thrown away and the next one tried, then a fresh search.
     */
    private CompletableFuture<Location> fromCache(World world, WorldConfig config) {
        Optional<Location> next = plugin.getLocationCache().poll(world.getName());
        if (next.isEmpty()) {
            return LocationFinder.findSafe(world, config, plugin.getRegionGuard());
        }
        Location spot = next.get();
        return LocationFinder.recheck(world, spot, config, plugin.getRegionGuard()).thenCompose(ok -> {
            if (ok) return CompletableFuture.completedFuture(spot);
            com.ttsstudio.safertp.safety.RtpStats.count(world.getName(), "cache-stale");
            return fromCache(world, config);
        });
    }

    private final java.util.Map<String, Long> lastNoSiteWarn = new ConcurrentHashMap<>();

    /** A world that runs out of spots (the End, mostly void): tell the console, at most once per 5 minutes. */
    private void warnNoSite(NoSafeLocationException e) {
        long now = System.currentTimeMillis();
        Long last = lastNoSiteWarn.get(e.worldName());
        if (last != null && now - last < 5 * 60_000L) return;
        lastNoSiteWarn.put(e.worldName(), now);
        PluginLog.of(plugin).warn("No safe spot in '{}' after {} attempts: raise max-attempts for it in worlds.yml "
            + "(/rtp info shows why spots were discarded).", e.worldName(), e.attempts());
    }

    /** Per-world flag on the player: has already done an RTP there (first-max-radius no longer applies). */
    private NamespacedKey travelledKey(World world) {
        return new NamespacedKey(plugin, "travelled_" + world.getName().toLowerCase(java.util.Locale.ROOT)
            .replaceAll("[^a-z0-9._-]", "_"));
    }

    private boolean hasTravelled(Player player, World world) {
        return player.getPersistentDataContainer().has(travelledKey(world), PersistentDataType.BYTE);
    }

    private void markTravelled(Player player, World world) {
        player.getPersistentDataContainer().set(travelledKey(world), PersistentDataType.BYTE, (byte) 1);
    }

    /** Protection, particles and sound for a player who just landed (command and portal). */
    public void applyArrivalEffects(Player player, Location loc) {
        int invuln = plugin.getConfigManager().arrivalInvulnerabilitySeconds();
        if (invuln > 0) {
            plugin.getArrivalShield().grant(player.getUniqueId(), invuln * 1000L);
        }

        if (plugin.getConfigManager().arrivalParticlesEnabled()) {
            if (!Particles.spawn(loc.getWorld(), loc.clone().add(0, 1, 0),
                    plugin.getConfigManager().arrivalParticleCount(),
                    0.5, 0.8, 0.5, 0.05, plugin.getConfigManager().arrivalParticleType())) {
                PluginLog.of(plugin).warn("Invalid arrival particle type: {}",
                    plugin.getConfigManager().arrivalParticleType());
            }
        }

        if (plugin.getConfigManager().arrivalSoundEnabled()) {
            String sound = plugin.getConfigManager().arrivalSoundType();
            if (!Sounds.exists(sound)) {
                PluginLog.of(plugin).warn("Invalid arrival sound type: {}", sound);
            } else {
                for (Player near : loc.getWorld().getPlayers()) {
                    if (near.getLocation().distanceSquared(loc) > 32 * 32) continue;
                    Sounds.play(near, loc, sound,
                        plugin.getConfigManager().arrivalSoundVolume(),
                        plugin.getConfigManager().arrivalSoundPitch());
                }
            }
        }
    }

    private void checkBiomeDiscovery(Player player, Location loc) {
        if (!plugin.getConfigManager().discoveryEnabled()) return;
        BiomeDiscoveryTracker tracker = plugin.getDiscoveryTracker();
        if (tracker == null) return;

        NamespacedKey key = ((Keyed) loc.getWorld().getBiome(loc)).getKey();
        String biomeName = formatBiomeName(key.getKey());

        if (!tracker.discover(player.getUniqueId(), biomeName)) return;

        TagResolver biome = Placeholder.component("biome", biomeComponent(key, biomeName));
        String titleStr    = plugin.getMessagesConfig().getString("discovery-title", "<gold>New Discovery!");
        String subtitleStr = plugin.getMessagesConfig().getString("discovery-subtitle", "<yellow><biome>");
        String chatStr     = plugin.getMessagesConfig().getString("discovery-chat", "New biome: <biome>");

        Texts.title(player, MM.deserialize(titleStr), MM.deserialize(subtitleStr, biome), 10, 60, 10);
        Texts.send(player, MM.deserialize(chatStr, biome));

        if (plugin.getConfigManager().discoverySoundEnabled()) {
            if (!Sounds.play(player, plugin.getConfigManager().discoverySoundType(),
                    plugin.getConfigManager().discoverySoundVolume(),
                    plugin.getConfigManager().discoverySoundPitch())) {
                PluginLog.of(plugin).warn("Invalid discovery sound: {}",
                    plugin.getConfigManager().discoverySoundType());
            }
        }

        CompletableFuture.runAsync(() -> {
            try { tracker.save(); } catch (RuntimeException e) {
                PluginLog.of(plugin).error("Failed to save discoveries", e);
            }
        });
    }

    /**
     * Biome name for the player: {@code biome-names.<key>} from the lang file if set, otherwise
     * the client's own translation (each player sees it in their game language).
     */
    private Component biomeComponent(NamespacedKey key, String fallback) {
        String custom = plugin.getMessagesConfig().optional("biome-names." + key.getKey());
        if (custom != null && !custom.isBlank()) return MM.deserialize(custom);
        return Component.translatable("biome." + key.getNamespace() + "." + key.getKey(), fallback);
    }

    private static String formatBiomeName(String key) {
        return Arrays.stream(key.split("_"))
            .map(w -> Character.toUpperCase(w.charAt(0)) + w.substring(1).toLowerCase(java.util.Locale.ROOT))
            .collect(Collectors.joining(" "));
    }

    private String msg(String key) {
        return plugin.getMessagesConfig().getString(key, "<red>Missing: " + key);
    }

    /** Display name of a world: {@code world-names.<world>} from the lang file, else its id. */
    private String worldName(World world) {
        String custom = plugin.getMessagesConfig().optional("world-names." + world.getName());
        return custom != null && !custom.isBlank() ? custom : world.getName();
    }
}
