package com.uxplima.uxmessentials.homes.domain;

public record HomeLimit(int cap, boolean unlimited) {

    public static HomeLimit of(int cap) {
        if (cap < 0) {
            throw new IllegalArgumentException("home limit must not be negative: " + cap);
        }
        return new HomeLimit(cap, false);
    }

    public static HomeLimit noLimit() {
        return new HomeLimit(Integer.MAX_VALUE, true);
    }

    public boolean isReachedAt(int currentCount) {
        return !unlimited && currentCount >= cap;
    }

    public int maxSlots(int unlimitedCap) {
        return unlimited ? unlimitedCap : cap;
    }
}
