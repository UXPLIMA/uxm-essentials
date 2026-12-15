package com.uxplima.uxmessentials.villagers.domain;

public record FollowRange(double range) {

    public FollowRange {
        if (!(range > 0) || !Double.isFinite(range)) {
            throw new IllegalArgumentException("follow range must be a strictly positive, finite number: " + range);
        }
    }

    public double rangeSquared() {
        return range * range;
    }

    public boolean shouldMove(boolean sameWorld, double distanceSquared) {
        if (distanceSquared < 0) {
            throw new IllegalArgumentException("distanceSquared must not be negative: " + distanceSquared);
        }
        return sameWorld && distanceSquared <= rangeSquared();
    }
}
