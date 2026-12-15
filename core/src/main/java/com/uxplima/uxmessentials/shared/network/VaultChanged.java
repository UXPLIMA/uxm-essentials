package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record VaultChanged(String originServer, UUID owner, int vaultIndex) implements NetworkMessage {

    public VaultChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(owner, "owner");
        if (vaultIndex < 1) {
            throw new IllegalArgumentException("vaultIndex must be positive: " + vaultIndex);
        }
    }

    @Override
    public MessageType type() {
        return MessageType.VAULT_CHANGED;
    }
}
