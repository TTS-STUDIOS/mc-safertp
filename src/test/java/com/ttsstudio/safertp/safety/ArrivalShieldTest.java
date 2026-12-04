package com.ttsstudio.safertp.safety;

import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class ArrivalShieldTest {

    @Test
    void protectsUntilTheTimeRunsOut() {
        AtomicLong now = new AtomicLong(1000);
        ArrivalShield s = new ArrivalShield(now::get);
        UUID id = UUID.randomUUID();
        s.grant(id, 5000);
        assertTrue(s.isProtected(id));
        now.set(5999);
        assertTrue(s.isProtected(id));
        now.set(6000);
        assertFalse(s.isProtected(id));
    }

    @Test
    void endsWhenThePlayerAttacks() {
        ArrivalShield s = new ArrivalShield(() -> 0);
        UUID id = UUID.randomUUID();
        s.grant(id, 5000);
        assertTrue(s.end(id));
        assertFalse(s.isProtected(id));
        assertFalse(s.end(id), "nothing left to end");
    }

    @Test
    void zeroSecondsGrantsNothing() {
        ArrivalShield s = new ArrivalShield(() -> 0);
        UUID id = UUID.randomUUID();
        s.grant(id, 0);
        assertFalse(s.isProtected(id));
    }
}
