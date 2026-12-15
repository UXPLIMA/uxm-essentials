package com.uxplima.uxmessentials.teleport.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;

public record PlayerTeleporting(PlayerRef player, TeleportKind kind, Position to) implements TeleportProposal {

    public PlayerTeleporting {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(to, "to");
    }
}
