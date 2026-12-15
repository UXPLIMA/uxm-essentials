package com.uxplima.uxmessentials.teleport.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.teleport.domain.BackCause;

public record BackLocationCaptured(PlayerRef player, Position position, BackCause cause) implements TeleportEvent {

    public BackLocationCaptured {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(cause, "cause");
    }
}
