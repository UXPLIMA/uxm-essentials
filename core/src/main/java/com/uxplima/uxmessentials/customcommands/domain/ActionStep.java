package com.uxplima.uxmessentials.customcommands.domain;

import java.time.Duration;
import java.util.Objects;

public record ActionStep(String token, Duration offset) {

    public ActionStep {
        token = Objects.requireNonNull(token, "token").strip();
        if (token.isBlank()) {
            throw new IllegalArgumentException("an action token must not be blank");
        }
        Objects.requireNonNull(offset, "offset");
        if (offset.isNegative()) {
            throw new IllegalArgumentException("an action offset must not be negative: " + offset);
        }
    }

    public static ActionStep now(String token) {
        return new ActionStep(token, Duration.ZERO);
    }

    public boolean delayed() {
        return !offset.isZero();
    }
}
