package com.uxplima.uxmessentials.vaults.domain;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record VaultId(UUID owner, int index) {

    public VaultId {
        Objects.requireNonNull(owner, "owner");
        if (index < 1) {
            throw new IllegalArgumentException("vault index must be at least 1: " + index);
        }
    }

    public static VaultId of(PlayerRef owner, int index) {
        return new VaultId(Objects.requireNonNull(owner, "owner").uuid(), index);
    }
}
