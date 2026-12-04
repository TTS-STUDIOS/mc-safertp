package com.ttsstudio.safertp.safety;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** "Protected until" per player after an RTP arrival; ends early when the player attacks. */
public final class ArrivalShield {

    private final Map<UUID, Long> until = new ConcurrentHashMap<>();
    private final LongSupplier clock;

    public ArrivalShield() {
        this(System::currentTimeMillis);
    }

    public ArrivalShield(LongSupplier clock) {
        this.clock = clock;
    }

    public void grant(UUID id, long millis) {
        if (millis > 0) until.put(id, clock.getAsLong() + millis);
    }

    public boolean isProtected(UUID id) {
        Long end = until.get(id);
        if (end == null) return false;
        if (clock.getAsLong() < end) return true;
        until.remove(id, end);
        return false;
    }

    /** @return true if the player was protected and now is not */
    public boolean end(UUID id) {
        return until.remove(id) != null;
    }

    public void clear() {
        until.clear();
    }
}
