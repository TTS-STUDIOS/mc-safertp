package com.ttsstudio.safertp.command;

import java.util.Locale;

public final class PlaytimeGate {

    private static final double TICKS_PER_HOUR = 72_000.0;

    private PlaytimeGate() {
    }

    public static double missingHours(long playedTicks, double requiredHours) {
        if (requiredHours <= 0) return 0;
        return Math.max(0, requiredHours - playedTicks / TICKS_PER_HOUR);
    }

    public static String format(double hours) {
        double up = Math.ceil(hours * 10) / 10.0;
        return up == Math.rint(up) ? String.valueOf((long) up) : String.format(Locale.ROOT, "%.1f", up);
    }
}
