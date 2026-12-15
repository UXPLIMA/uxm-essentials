package com.uxplima.uxmessentials.worlds.application;

import java.time.Duration;
import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AutoUnloadPolicy {

    private AutoUnloadPolicy() {}

    public static boolean shouldUnload(int playerCount, Duration idleFor, Duration threshold) {
        Objects.requireNonNull(idleFor, "idleFor");
        Objects.requireNonNull(threshold, "threshold");
        return threshold.compareTo(Duration.ZERO) > 0 && playerCount == 0 && idleFor.compareTo(threshold) >= 0;
    }
}
