package com.uxplima.uxmessentials.vaults.domain;

public record VaultAmount(int cap, boolean unlimited) {

    public static VaultAmount of(int cap) {
        if (cap < 0) {
            throw new IllegalArgumentException("vault amount must not be negative: " + cap);
        }
        return new VaultAmount(cap, false);
    }

    public static VaultAmount noLimit() {
        return new VaultAmount(Integer.MAX_VALUE, true);
    }

    public boolean allows(int index) {
        return unlimited || index <= cap;
    }
}
