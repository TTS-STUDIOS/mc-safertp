package com.ttsstudio.safertp.safety;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/** Counters for {@code /rtp info}: why spots were thrown away. */
public final class RtpStats {

    private static final Map<String, LongAdder> COUNTS = new ConcurrentHashMap<>();

    private RtpStats() {}

    public static void count(String world, String reason) {
        COUNTS.computeIfAbsent(world + "|" + reason, k -> new LongAdder()).increment();
    }

    public static Map<String, Long> snapshot() {
        Map<String, Long> out = new TreeMap<>();
        COUNTS.forEach((k, v) -> out.put(k, v.sum()));
        return out;
    }

    public static void reset() {
        COUNTS.clear();
    }
}
