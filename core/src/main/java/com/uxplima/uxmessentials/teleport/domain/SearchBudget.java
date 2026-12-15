package com.uxplima.uxmessentials.teleport.domain;

public record SearchBudget(int maxAttempts, int maxChunkLoads, long maxWallClockMillis) {

    public SearchBudget {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1: " + maxAttempts);
        }
        if (maxChunkLoads < 1) {
            throw new IllegalArgumentException("maxChunkLoads must be >= 1: " + maxChunkLoads);
        }
        if (maxWallClockMillis < 1) {
            throw new IllegalArgumentException("maxWallClockMillis must be >= 1: " + maxWallClockMillis);
        }
    }

    public boolean allowsAnotherAttempt(int attempts, int chunkLoads, long elapsedMillis) {
        return attempts < maxAttempts && chunkLoads < maxChunkLoads && elapsedMillis < maxWallClockMillis;
    }
}
