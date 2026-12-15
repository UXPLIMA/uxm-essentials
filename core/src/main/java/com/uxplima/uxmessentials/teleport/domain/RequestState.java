package com.uxplima.uxmessentials.teleport.domain;

public final class RequestState {

    public enum Phase {
        PENDING,
        ACCEPTED,
        COMPLETED,
        DENIED,
        CANCELLED,
        EXPIRED
    }

    private final Phase phase;

    private RequestState(Phase phase) {
        this.phase = phase;
    }

    public static RequestState pending() {
        return new RequestState(Phase.PENDING);
    }

    public Phase phase() {
        return phase;
    }

    public boolean isPending() {
        return phase == Phase.PENDING;
    }

    public boolean isTerminal() {
        return phase != Phase.PENDING && phase != Phase.ACCEPTED;
    }

    public RequestState accept() {
        return transitionFromPending(Phase.ACCEPTED);
    }

    public RequestState deny() {
        return transitionFromPending(Phase.DENIED);
    }

    public RequestState cancel() {
        return transitionFromPending(Phase.CANCELLED);
    }

    public RequestState expire() {
        return transitionFromPending(Phase.EXPIRED);
    }

    public RequestState complete() {
        if (phase != Phase.ACCEPTED) {
            throw new IllegalStateException("only an accepted request completes, was " + phase);
        }
        return new RequestState(Phase.COMPLETED);
    }

    private RequestState transitionFromPending(Phase next) {
        if (phase != Phase.PENDING) {
            throw new IllegalStateException("expected PENDING to reach " + next + ", was " + phase);
        }
        return new RequestState(next);
    }
}
