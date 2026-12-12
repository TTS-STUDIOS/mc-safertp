package com.ttsstudio.safertp;

import com.ttsstudio.safertp.finder.LocationFinder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReviewFixesTest {

    private static boolean solid(int y) {
        return y <= 40 || y >= 60;
    }

    @Test
    void aNetherTeleportLandsUnderTheRoof() {
        int feet = LocationFinder.standableBelowCeiling(
            ReviewFixesTest::solid, y -> !solid(y), 0, 127);

        assertEquals(41, feet, "on the cave floor, not on top of the bedrock roof at 128");
    }

    @Test
    void aSolidNetherColumnHasNowhereToStand() {
        assertEquals(Integer.MIN_VALUE,
            LocationFinder.standableBelowCeiling(y -> true, y -> false, 0, 127));
    }
}
