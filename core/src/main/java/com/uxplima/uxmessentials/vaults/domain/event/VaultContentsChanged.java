package com.uxplima.uxmessentials.vaults.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record VaultContentsChanged(PlayerRef owner, int index, Instant at) implements VaultEvent {

    public VaultContentsChanged {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(at, "at");
        if (index < 1) {
            throw new IllegalArgumentException("vault index must be at least 1: " + index);
        }
    }
}
