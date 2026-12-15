package com.uxplima.uxmessentials.homes.domain;

public record HomeSlot(int index) {

    public HomeSlot {
        if (index < 0) {
            throw new IllegalArgumentException("home slot must not be negative: " + index);
        }
    }

    public static HomeSlot of(int index) {
        return new HomeSlot(index);
    }

    public int displayNumber() {
        return index + 1;
    }
}
