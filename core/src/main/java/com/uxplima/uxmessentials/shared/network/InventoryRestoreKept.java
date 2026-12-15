package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record InventoryRestoreKept(String originServer, UUID player) implements NetworkMessage {

    public InventoryRestoreKept {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(player, "player");
    }

    @Override
    public MessageType type() {
        return MessageType.INVENTORY_RESTORE_KEPT;
    }
}
