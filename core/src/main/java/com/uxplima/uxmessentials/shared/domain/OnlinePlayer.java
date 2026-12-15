package com.uxplima.uxmessentials.shared.domain;

import java.util.Objects;

public record OnlinePlayer(PlayerRef player, String server) {

    public OnlinePlayer {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(server, "server");
        if (server.isBlank()) {
            throw new IllegalArgumentException("server must not be blank");
        }
    }
}
