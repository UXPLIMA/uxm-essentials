package com.uxplima.uxmessentials.vote.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record QueuedReward(PlayerRef player, List<String> commands, Instant queuedAt) {

    public QueuedReward {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(queuedAt, "queuedAt");
        commands = List.copyOf(commands);
    }
}
