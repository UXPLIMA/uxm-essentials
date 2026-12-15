package com.uxplima.uxmessentials.playerwarps.domain;

import java.util.Objects;

public record BayesianRating(int confidence) {

    public BayesianRating {
        if (confidence < 0) {
            throw new IllegalArgumentException("rating confidence must not be negative: " + confidence);
        }
    }

    public RatingSummary summarise(RatingTally tally, double globalMean) {
        Objects.requireNonNull(tally, "tally");
        if (tally.count() == 0) {
            return RatingSummary.empty();
        }
        double average = (double) tally.sum() / tally.count();
        double score = (confidence * globalMean + tally.sum()) / (confidence + tally.count());
        return RatingSummary.of(tally.sum(), tally.count(), average, score);
    }
}
