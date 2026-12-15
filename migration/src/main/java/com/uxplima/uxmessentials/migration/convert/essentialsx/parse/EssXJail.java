package com.uxplima.uxmessentials.migration.convert.essentialsx.parse;

import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record EssXJail(
        String jailName, Optional<Long> wallClockExpiryEpochMillis, Optional<Long> onlineMillisRemaining) {

    public EssXJail {
        Objects.requireNonNull(jailName, "jailName");
        Objects.requireNonNull(wallClockExpiryEpochMillis, "wallClockExpiryEpochMillis");
        Objects.requireNonNull(onlineMillisRemaining, "onlineMillisRemaining");
        if (jailName.isBlank()) {
            throw new IllegalArgumentException("jailName must not be blank");
        }
    }
}
