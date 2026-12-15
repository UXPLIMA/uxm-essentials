package com.uxplima.uxmessentials.vote.domain;

public record VotePartyCounter(int count, int threshold) {

    public VotePartyCounter {
        if (count < 0) {
            throw new IllegalArgumentException("count must not be negative: " + count);
        }
        if (threshold < 1) {
            throw new IllegalArgumentException("threshold must be at least one: " + threshold);
        }
    }

    public VotePartyCounter incremented() {
        return new VotePartyCounter(count + 1, threshold);
    }

    public boolean isReached() {
        return count >= threshold;
    }

    public VotePartyCounter reset() {
        return new VotePartyCounter(0, threshold);
    }
}
