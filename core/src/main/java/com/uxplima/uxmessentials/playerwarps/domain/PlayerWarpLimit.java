package com.uxplima.uxmessentials.playerwarps.domain;

public record PlayerWarpLimit(int cap, boolean unlimited) {

    public static PlayerWarpLimit of(int cap) {
        if (cap < 0) {
            throw new IllegalArgumentException("player warp limit must not be negative: " + cap);
        }
        return new PlayerWarpLimit(cap, false);
    }

    public static PlayerWarpLimit noLimit() {
        return new PlayerWarpLimit(Integer.MAX_VALUE, true);
    }

    public boolean isReachedAt(int currentCount) {
        return !unlimited && currentCount >= cap;
    }
}
