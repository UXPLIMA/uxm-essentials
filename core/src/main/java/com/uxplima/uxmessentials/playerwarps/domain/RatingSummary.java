package com.uxplima.uxmessentials.playerwarps.domain;

public record RatingSummary(long sum, int count, double average, double score) {

    public RatingSummary {
        if (sum < 0) {
            throw new IllegalArgumentException("rating sum must not be negative: " + sum);
        }
        if (count < 0) {
            throw new IllegalArgumentException("rating count must not be negative: " + count);
        }
        if (!Double.isFinite(average)) {
            throw new IllegalArgumentException("rating average must be finite: " + average);
        }
        if (!Double.isFinite(score)) {
            throw new IllegalArgumentException("rating score must be finite: " + score);
        }
    }

    public static RatingSummary empty() {
        return new RatingSummary(0L, 0, 0.0, 0.0);
    }

    public static RatingSummary of(long sum, int count, double average, double score) {
        return new RatingSummary(sum, count, average, score);
    }
}
