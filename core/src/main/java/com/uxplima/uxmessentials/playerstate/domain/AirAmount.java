package com.uxplima.uxmessentials.playerstate.domain;

public record AirAmount(int ticks) {

    public static final int TICKS_PER_SECOND = 20;

    public static AirAmount ofTicks(int requested, int maximumTicks) {
        int cap = Math.max(0, maximumTicks);
        int clamped = Math.max(0, Math.min(requested, cap));
        return new AirAmount(clamped);
    }

    public static AirAmount ofSeconds(int seconds, int maximumTicks) {
        long requested = (long) seconds * TICKS_PER_SECOND;
        int bounded = (int) Math.max(Integer.MIN_VALUE, Math.min(requested, Integer.MAX_VALUE));
        return ofTicks(bounded, maximumTicks);
    }

    public int seconds() {
        return ticks / TICKS_PER_SECOND;
    }
}
