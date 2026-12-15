package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record PlayerSettingsChanged(String originServer, UUID player) implements NetworkMessage {

    public PlayerSettingsChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(player, "player");
    }

    @Override
    public MessageType type() {
        return MessageType.PLAYER_SETTINGS_CHANGED;
    }
}
