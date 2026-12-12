package com.ttsstudio.safertp.config;

import org.bukkit.block.Biome;
import java.util.List;
import java.util.Set;

public record WorldConfig(
    String worldName,
    boolean enabled,
    int minRadius,
    int maxRadius,
    int centerX,
    int centerZ,
    Set<Biome> biomeWhitelist,
    Set<Biome> biomeBlacklist,
    int maxAttempts,
    double cost,
    int firstMaxRadius,
    List<AvoidZone> avoidZones
) {

    public record AvoidZone(int x, int z, int radius) {
        public boolean contains(int bx, int bz) {
            long dx = (long) bx - x, dz = (long) bz - z;
            return dx * dx + dz * dz <= (long) radius * radius;
        }
    }

    public WorldConfig(String worldName, boolean enabled, int minRadius, int maxRadius, int centerX, int centerZ,
                       Set<Biome> biomeWhitelist, Set<Biome> biomeBlacklist, int maxAttempts, double cost,
                       int firstMaxRadius) {
        this(worldName, enabled, minRadius, maxRadius, centerX, centerZ, biomeWhitelist, biomeBlacklist,
            maxAttempts, cost, firstMaxRadius, List.of());
    }

    public boolean isAvoided(int bx, int bz) {
        for (AvoidZone z : avoidZones) if (z.contains(bx, bz)) return true;
        return false;
    }

    public boolean ringFullyAvoided() {
        return discFullyAvoided(maxRadius);
    }

    public boolean firstRingFullyAvoided() {
        return firstMaxRadius > 0 && firstMaxRadius < maxRadius && discFullyAvoided(firstMaxRadius);
    }

    private boolean discFullyAvoided(int outerRadius) {
        for (AvoidZone z : avoidZones) {
            double gap = Math.hypot((double) z.x() - centerX, (double) z.z() - centerZ);
            if (gap + outerRadius <= z.radius()) return true;
        }
        return false;
    }

    public boolean centerAvoided() {
        return isAvoided(centerX, centerZ);
    }

    public boolean hasFirstTrip() {
        return firstMaxRadius > 0 && firstMaxRadius < maxRadius && !firstRingFullyAvoided();
    }

    public WorldConfig firstTrip() {
        if (!hasFirstTrip()) return this;
        return new WorldConfig(worldName, enabled, Math.min(minRadius, firstMaxRadius), firstMaxRadius,
            centerX, centerZ, biomeWhitelist, biomeBlacklist, maxAttempts, cost, 0, avoidZones);
    }
}
