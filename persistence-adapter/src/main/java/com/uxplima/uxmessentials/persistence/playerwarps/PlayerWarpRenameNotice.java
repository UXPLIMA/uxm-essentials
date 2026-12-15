package com.uxplima.uxmessentials.persistence.playerwarps;

import java.util.Objects;
import java.util.UUID;

public record PlayerWarpRenameNotice(UUID owner, String oldName, String newName) {

    public PlayerWarpRenameNotice {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(oldName, "oldName");
        Objects.requireNonNull(newName, "newName");
    }
}
