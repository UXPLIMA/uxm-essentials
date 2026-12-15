package com.uxplima.uxmessentials.npc.domain;

public record NpcLimit(int cap, boolean unlimited) {

    public static NpcLimit of(int cap) {
        if (cap < 0) {
            throw new IllegalArgumentException("npc limit must not be negative: " + cap);
        }
        return new NpcLimit(cap, false);
    }

    public static NpcLimit noLimit() {
        return new NpcLimit(Integer.MAX_VALUE, true);
    }

    public boolean isReachedAt(int currentCount) {
        return !unlimited && currentCount >= cap;
    }
}
