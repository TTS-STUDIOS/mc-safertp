package com.ttsstudio.safertp.safety;

import com.ttsstudio.safertp.config.WorldConfig;
import com.ttsstudio.safertp.integration.RegionGuard;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

public final class SafetyChecker {

    public static final Set<String> DANGEROUS_FLOOR = Set.of(
        "LAVA", "FIRE", "MAGMA_BLOCK", "CAMPFIRE", "SOUL_FIRE",
        "CACTUS", "SWEET_BERRY_BUSH", "WITHER_ROSE", "POWDER_SNOW"
    );

    /** Blocks that hurt or spread onto a player standing next to them. */
    public static final Set<String> DANGEROUS_NEIGHBOUR = Set.of(
        "LAVA", "FIRE", "SOUL_FIRE", "CACTUS", "MAGMA_BLOCK"
    );

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private SafetyChecker() {}

    public static boolean isSafe(Location loc, WorldConfig config) {
        return isSafe(loc, config, null);
    }

    public static boolean isSafe(Location loc, WorldConfig config,
                                  @Nullable RegionGuard wgHook) {
        if (loc == null || loc.getWorld() == null) return false;

        String w = loc.getWorld().getName();
        if (!loc.getWorld().getWorldBorder().isInside(loc)) return fail(w, "border");

        if (config.isAvoided(loc.getBlockX(), loc.getBlockZ())) return fail(w, "avoid-zone");

        if (wgHook != null && wgHook.isInProtectedRegion(loc)) return fail(w, "protected");

        int y    = loc.getBlockY();
        int minY = loc.getWorld().getMinHeight() + 1;
        int maxY = loc.getWorld().getMaxHeight() - 2;
        if (y < minY || y > maxY) return fail(w, "height");

        Block feet  = loc.getBlock();
        Block head  = feet.getRelative(0, 1, 0);
        Block floor = feet.getRelative(0, -1, 0);

        if (!isPassable(feet.getType())) return fail(w, "blocked");
        if (!isPassable(head.getType())) return fail(w, "blocked");
        if (!floor.getType().isSolid()) return fail(w, "no-floor");
        if (DANGEROUS_FLOOR.contains(floor.getType().name())) return fail(w, "hazard-floor");

        for (int[] d : SIDES) {
            if (DANGEROUS_NEIGHBOUR.contains(feet.getRelative(d[0], 0, d[1]).getType().name())) return fail(w, "hazard-side");
            if (DANGEROUS_NEIGHBOUR.contains(head.getRelative(d[0], 0, d[1]).getType().name())) return fail(w, "hazard-side");
        }
        if (DANGEROUS_NEIGHBOUR.contains(head.getRelative(0, 1, 0).getType().name())) return fail(w, "hazard-side");

        Biome biome = loc.getWorld().getBiome(loc.getBlockX(), y, loc.getBlockZ());
        if (!config.biomeWhitelist().isEmpty() && !config.biomeWhitelist().contains(biome)) return fail(w, "biome");
        if (config.biomeBlacklist().contains(biome)) return fail(w, "biome");

        String ring = StepRing.check((dx, dy, dz) -> feet.getRelative(dx, dy, dz).getType(),
            loc.getWorld().getEnvironment() == World.Environment.THE_END);
        if (ring != null) return fail(w, ring);

        return true;
    }

    private static boolean fail(String world, String reason) {
        RtpStats.count(world, reason);
        return false;
    }

    private static boolean isPassable(Material mat) {
        return mat == Material.AIR || mat == Material.CAVE_AIR || mat == Material.VOID_AIR;
    }
}
