package com.ttsstudio.safertp.integration;

import org.bukkit.Location;

import java.util.List;

/** Something that owns land a random teleport must not land on (WorldGuard, ClaimsForge). */
public interface RegionGuard {

    boolean isInProtectedRegion(Location loc);

    static RegionGuard all(List<RegionGuard> guards) {
        if (guards.isEmpty()) return null;
        if (guards.size() == 1) return guards.get(0);
        return loc -> {
            for (RegionGuard g : guards) {
                if (g.isInProtectedRegion(loc)) return true;
            }
            return false;
        };
    }
}
