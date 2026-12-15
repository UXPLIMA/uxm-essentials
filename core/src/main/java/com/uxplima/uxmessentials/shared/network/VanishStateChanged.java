package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record VanishStateChanged(
        String originServer,
        UUID player,
        String playerName,
        boolean vanished,
        int level,
        boolean departed,
        long run,
        long sequence)
        implements NetworkMessage {

    public static final long NO_SEQUENCE = 0L;

    public VanishStateChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(playerName, "playerName");
        if (originServer.isBlank()) {
            throw new IllegalArgumentException("originServer must not be blank");
        }
        if (level < 1) {
            throw new IllegalArgumentException("level must be >= 1: " + level);
        }
        if (departed && !vanished) {
            throw new IllegalArgumentException("a departure is sent only for a vanished player");
        }
    }

    public VanishStateChanged(String originServer, UUID player, String playerName, boolean vanished, int level) {
        this(originServer, player, playerName, vanished, level, false, ServerPing.NO_NONCE, NO_SEQUENCE);
    }

    @Override
    public MessageType type() {
        return MessageType.VANISH_STATE_CHANGED;
    }
}
