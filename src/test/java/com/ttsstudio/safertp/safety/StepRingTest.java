package com.ttsstudio.safertp.safety;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StepRingTest {

    /** Flat stone floor at dy=-1, air above, with overrides. */
    private static StepRing.Terrain flat() {
        return (dx, dy, dz) -> dy < 0 ? Material.STONE : Material.AIR;
    }

    private static StepRing.Terrain with(int ox, int oy, int oz, Material m) {
        StepRing.Terrain base = flat();
        return (dx, dy, dz) -> dx == ox && dy == oy && dz == oz ? m : base.at(dx, dy, dz);
    }

    @Test
    void flatGroundIsFine() {
        assertNull(StepRing.check(flat(), false));
        assertNull(StepRing.check(flat(), true));
    }

    @Test
    void lavaAtFloorLevelOneStepAway() {
        assertEquals("lava-step", StepRing.check(with(1, -1, 1, Material.LAVA), false));
    }

    @Test
    void lavaAtFeetOnADiagonal() {
        assertEquals("lava-beside", StepRing.check(with(-1, 0, 1, Material.LAVA), false));
    }

    @Test
    void cliffEdgeIsRefusedButASmallStepDownIsFine() {
        StepRing.Terrain hole = (dx, dy, dz) -> dx == 1 && dz == 0 && dy < 0 ? Material.AIR : flat().at(dx, dy, dz);
        assertEquals("drop", StepRing.check(hole, false));
        // floor two blocks lower: a step down, not a drop
        StepRing.Terrain step = (dx, dy, dz) -> dx == 1 && dz == 0 && dy == -1 ? Material.AIR
            : dx == 1 && dz == 0 && dy < -3 ? Material.STONE : dx == 1 && dz == 0 ? Material.AIR : flat().at(dx, dy, dz);
        assertNull(StepRing.check(step, false));
    }

    @Test
    void lavaAtTheBottomOfAStepDown() {
        StepRing.Terrain t = (dx, dy, dz) -> dx == 0 && dz == 1 && dy == -1 ? Material.AIR
            : dx == 0 && dz == 1 && dy == -2 ? Material.LAVA : flat().at(dx, dy, dz);
        assertEquals("lava-step", StepRing.check(t, false));
    }

    @Test
    void endNeedsSolidGroundTwoBlocksOut() {
        StepRing.Terrain t = (dx, dy, dz) -> dx == 2 && dz == 2 && dy < 0 ? Material.AIR : flat().at(dx, dy, dz);
        assertNull(StepRing.check(t, false), "elsewhere only the first ring counts");
        assertEquals("end-edge", StepRing.check(t, true));
    }

    @Test
    void hazardFloorBesideIsRefused() {
        assertEquals("hazard-step", StepRing.check(with(0, -1, -1, Material.MAGMA_BLOCK), false));
    }
}
