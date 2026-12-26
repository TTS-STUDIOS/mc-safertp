package com.ttsstudio.safertp.safety;

import com.ttsstudio.sdk.travel.SafeSpot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DangerousMaterialsTest {

    @Test
    void nobodyLandsOnWhatHurts() {
        for (String n : new String[]{"LAVA", "FIRE", "SOUL_FIRE", "MAGMA_BLOCK", "CAMPFIRE", "SOUL_CAMPFIRE",
            "CACTUS", "SWEET_BERRY_BUSH", "WITHER_ROSE", "POWDER_SNOW"}) assertTrue(SafeSpot.HURTS.contains(n), n);
        assertFalse(SafeSpot.HURTS.contains("STONE"));
        assertFalse(SafeSpot.HURTS.contains("GRASS_BLOCK"));
    }

    @Test
    void neighbourSetCoversLavaFireCactus() {
        for (String n : new String[]{"LAVA", "FIRE", "SOUL_FIRE", "CACTUS", "MAGMA_BLOCK"})
            assertTrue(SafetyChecker.DANGEROUS_NEIGHBOUR.contains(n), n);
        assertFalse(SafetyChecker.DANGEROUS_NEIGHBOUR.contains("STONE"));
    }
}
