package com.uxplima.uxmessentials.playerwarps.domain;

public record VisitSummary(long count, int uniqueVisitors) {

    public VisitSummary {
        if (count < 0) {
            throw new IllegalArgumentException("visit count must not be negative: " + count);
        }
        if (uniqueVisitors < 0) {
            throw new IllegalArgumentException("unique visitors must not be negative: " + uniqueVisitors);
        }
    }

    public static VisitSummary empty() {
        return new VisitSummary(0L, 0);
    }

    public VisitSummary incremented() {
        return new VisitSummary(count + 1, uniqueVisitors);
    }
}
