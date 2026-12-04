package com.ttsstudio.safertp.finder;

import org.bukkit.Location;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class LocationCacheTtlTest {

    @Test
    void expiredSpotsAreDroppedNotUsed() {
        AtomicLong now = new AtomicLong(0);
        LocationCache c = new LocationCache(6, 2, 30 * 60_000L, now::get);
        c.offer("world", new Location(null, 1, 64, 1));
        now.set(10 * 60_000L);
        c.offer("world", new Location(null, 2, 64, 2));
        now.set(35 * 60_000L);
        var next = c.poll("world");
        assertTrue(next.isPresent());
        assertEquals(2, next.get().getBlockX(), "the 35-minute-old spot was thrown away");
        assertTrue(c.poll("world").isEmpty());
    }
}
