package com.uxplima.uxmessentials.playerwarps.domain;

public record RatingTally(long sum, int count) {

    public RatingTally {
        if (sum < 0) {
            throw new IllegalArgumentException("rating sum must not be negative: " + sum);
        }
        if (count < 0) {
            throw new IllegalArgumentException("rating count must not be negative: " + count);
        }
    }

    public static RatingTally empty() {
        return new RatingTally(0L, 0);
    }
}
