package com.uxplima.uxmessentials.security.domain;

public record LockoutPolicy(int maxAttempts) {

    public LockoutPolicy {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least 1: " + maxAttempts);
        }
    }

    public AttemptOutcome evaluate(int failuresSoFar) {
        if (failuresSoFar < 0) {
            throw new IllegalArgumentException("failuresSoFar must not be negative: " + failuresSoFar);
        }
        return failuresSoFar >= maxAttempts ? AttemptOutcome.LOCKED_OUT : AttemptOutcome.RETRY;
    }

    public int remaining(int failuresSoFar) {
        return Math.max(0, maxAttempts - Math.max(0, failuresSoFar));
    }

    public enum AttemptOutcome {
        RETRY,

        LOCKED_OUT
    }
}
