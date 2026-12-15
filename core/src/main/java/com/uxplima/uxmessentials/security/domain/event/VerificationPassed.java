package com.uxplima.uxmessentials.security.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record VerificationPassed(PlayerRef player) implements SecurityEvent {

    public VerificationPassed {
        Objects.requireNonNull(player, "player");
    }
}
