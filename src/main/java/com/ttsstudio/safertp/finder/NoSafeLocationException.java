package com.ttsstudio.safertp.finder;

public class NoSafeLocationException extends RuntimeException {
    private final String worldName;
    private final int attempts;

    public NoSafeLocationException(String worldName, int attempts) {
        super("No safe location found in world '" + worldName + "' after " + attempts + " attempts.");
        this.worldName = worldName;
        this.attempts = attempts;
    }

    public String worldName() { return worldName; }

    public int attempts() { return attempts; }
}
