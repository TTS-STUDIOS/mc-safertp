package com.ttsstudio.safertp.finder;

import org.bukkit.Location;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class LocationCache {

    private final Map<String, Deque<Entry>> cache = new ConcurrentHashMap<>();
    private final int maxPerWorld;
    private final int refillThreshold;
    private final long ttlMillis;
    private final java.util.function.LongSupplier clock;

    private record Entry(Location loc, long at) {}

    public LocationCache(int maxPerWorld, int refillThreshold) {
        this(maxPerWorld, refillThreshold, Long.MAX_VALUE, System::currentTimeMillis);
    }

    /** Spots older than {@code ttlMillis} are dropped instead of used. */
    public LocationCache(int maxPerWorld, int refillThreshold, long ttlMillis,
                         java.util.function.LongSupplier clock) {
        this.maxPerWorld = maxPerWorld;
        this.refillThreshold = refillThreshold;
        this.ttlMillis = ttlMillis;
        this.clock = clock;
    }

    public Optional<Location> poll(String worldName) {
        Deque<Entry> deque = cache.get(worldName);
        if (deque == null) return Optional.empty();
        synchronized (deque) {
            Entry e;
            while ((e = deque.poll()) != null) {
                if (clock.getAsLong() - e.at() <= ttlMillis) return Optional.of(e.loc());
                com.ttsstudio.safertp.safety.RtpStats.count(worldName, "cache-expired");
            }
            return Optional.empty();
        }
    }

    public boolean offer(String worldName, Location loc) {
        Deque<Entry> deque = cache.computeIfAbsent(worldName, k -> new ArrayDeque<>());
        synchronized (deque) {
            if (deque.size() >= maxPerWorld) return false;
            deque.offer(new Entry(loc.clone(), clock.getAsLong()));
            return true;
        }
    }

    public int size(String worldName) {
        Deque<Entry> deque = cache.get(worldName);
        if (deque == null) return 0;
        synchronized (deque) {
            return deque.size();
        }
    }

    public boolean needsRefill(String worldName) {
        return size(worldName) < refillThreshold;
    }

    public void clear(String worldName) {
        cache.remove(worldName);
    }

    public void clearAll() {
        cache.clear();
    }
}
