package com.uxplima.uxmessentials.migration.convert.essentialsx.parse;

import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record EssXMute(Optional<String> reason, Optional<Long> expiryEpochMillis) {

    public EssXMute {
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(expiryEpochMillis, "expiryEpochMillis");
    }
}
