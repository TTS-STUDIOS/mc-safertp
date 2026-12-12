package com.ttsstudio.safertp.safety;

import org.bukkit.Material;

public final class StepRing {

    @FunctionalInterface
    public interface Terrain {
        Material at(int dx, int dy, int dz);
    }

    public static final int MAX_DROP = 3;

    private StepRing() {}

    public static String check(Terrain t, boolean end) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                if (isLava(t.at(dx, 0, dz)) || isLava(t.at(dx, 1, dz))) return "lava-beside";
                String r = neighbour(t, dx, dz);
                if (r != null) return r;
            }
        }
        if (end) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) continue;
                    Material m = t.at(dx, -1, dz);
                    if (!m.isSolid() || SafetyChecker.DANGEROUS_FLOOR.contains(m.name())) return "end-edge";
                }
            }
        }
        return null;
    }

    private static String neighbour(Terrain t, int dx, int dz) {
        Material floor = t.at(dx, -1, dz);
        if (isLava(floor)) return "lava-step";
        if (floor.isSolid()) {
            return SafetyChecker.DANGEROUS_FLOOR.contains(floor.name()) ? "hazard-step" : null;
        }
        for (int d = 2; d <= MAX_DROP + 1; d++) {
            Material m = t.at(dx, -d, dz);
            if (isLava(m)) return "lava-step";
            if (m == Material.WATER) return null;
            if (m.isSolid()) return SafetyChecker.DANGEROUS_FLOOR.contains(m.name()) ? "hazard-step" : null;
        }
        return "drop";
    }

    private static boolean isLava(Material m) {
        return m == Material.LAVA;
    }
}
