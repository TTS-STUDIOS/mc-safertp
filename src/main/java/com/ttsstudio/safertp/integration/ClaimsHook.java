package com.ttsstudio.safertp.integration;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Optional;

/** ClaimsForge by reflection (no compile dependency): a spot is blocked within {@code margin} chunks of a claim. */
public final class ClaimsHook implements RegionGuard {

    private final Object manager;
    private final Method getClaim;
    private final int margin;

    private ClaimsHook(Object manager, Method getClaim, int margin) {
        this.manager = manager;
        this.getClaim = getClaim;
        this.margin = margin;
    }

    public static ClaimsHook setup(int margin) {
        Plugin p = Bukkit.getPluginManager().getPlugin("ClaimsForge");
        if (p == null || !p.isEnabled()) return null;
        try {
            Object mgr = p.getClass().getMethod("getClaimManager").invoke(p);
            Method m = mgr.getClass().getMethod("getClaim", String.class, int.class, int.class);
            return new ClaimsHook(mgr, m, Math.max(0, margin));
        } catch (ReflectiveOperationException | RuntimeException e) {
            Bukkit.getLogger().warning("[SafeRTP] ClaimsForge found but its claim lookup could not be linked: " + e);
            return null;
        }
    }

    @Override
    public boolean isInProtectedRegion(Location loc) {
        if (loc.getWorld() == null) return false;
        String world = loc.getWorld().getName();
        int cx = loc.getBlockX() >> 4;
        int cz = loc.getBlockZ() >> 4;
        try {
            for (int dx = -margin; dx <= margin; dx++) {
                for (int dz = -margin; dz <= margin; dz++) {
                    Object r = getClaim.invoke(manager, world, cx + dx, cz + dz);
                    if (r instanceof Optional<?> o && o.isPresent()) return true;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
        return false;
    }
}
