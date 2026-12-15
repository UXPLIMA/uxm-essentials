package com.uxplima.uxmessentials.teleport.domain;

public record WarmupCancelToggles(
        boolean cancelOnMove,
        boolean cancelOnRotate,
        boolean cancelOnDamage,
        boolean cancelOnInteract,
        double moveThreshold) {

    public WarmupCancelToggles {
        if (!Double.isFinite(moveThreshold) || moveThreshold < 0) {
            throw new IllegalArgumentException("moveThreshold must be finite and non-negative: " + moveThreshold);
        }
    }

    public static WarmupCancelToggles defaults() {
        return new WarmupCancelToggles(true, false, false, false, 0.0);
    }

    public boolean arms(WarmupCancelReason reason) {
        return switch (reason) {
            case MOVED -> cancelOnMove;
            case ROTATED -> cancelOnRotate;
            case DAMAGED -> cancelOnDamage;
            case INTERACTED -> cancelOnInteract;
            case ABORTED, QUIT, SUPERSEDED -> true;
        };
    }

    public boolean movePassesThreshold(double distance) {
        return distance > moveThreshold;
    }
}
