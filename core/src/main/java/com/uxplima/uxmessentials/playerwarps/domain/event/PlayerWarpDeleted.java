package com.uxplima.uxmessentials.playerwarps.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record PlayerWarpDeleted(PlayerRef owner, PlayerWarpName name) implements PlayerWarpEvent {

    public PlayerWarpDeleted {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
    }
}
