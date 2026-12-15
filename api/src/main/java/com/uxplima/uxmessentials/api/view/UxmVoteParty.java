package com.uxplima.uxmessentials.api.view;

public record UxmVoteParty(int count, int threshold) {

    public UxmVoteParty {
        if (count < 0) {
            throw new IllegalArgumentException("count must not be negative: " + count);
        }
        if (threshold < 1) {
            throw new IllegalArgumentException("threshold must be at least one: " + threshold);
        }
    }

    public int remaining() {
        return Math.max(0, threshold - count);
    }
}
