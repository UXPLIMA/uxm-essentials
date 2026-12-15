package com.uxplima.uxmessentials.security.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record VerificationFailed(PlayerRef player, int remainingAttempts) implements SecurityEvent {

    public VerificationFailed {
        Objects.requireNonNull(player, "player");
        if (remainingAttempts < 0) {
            throw new IllegalArgumentException("remainingAttempts must not be negative: " + remainingAttempts);
        }
    }
}
