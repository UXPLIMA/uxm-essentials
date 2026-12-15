package com.uxplima.uxmessentials.playerstate.domain;

public record FreezeDuration(int seconds) {

    public static final int TICKS_PER_SECOND = 20;

    public static final int MAX_SECONDS = 3_600;

    public FreezeDuration {
        if (seconds < 0) {
            seconds = 0;
        } else if (seconds > MAX_SECONDS) {
            seconds = MAX_SECONDS;
        }
    }

    public static FreezeDuration ofSeconds(int seconds) {
        return new FreezeDuration(seconds);
    }

    public int ticks() {
        return seconds * TICKS_PER_SECOND;
    }
}
