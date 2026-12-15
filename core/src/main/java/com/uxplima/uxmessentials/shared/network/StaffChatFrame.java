package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record StaffChatFrame(String originServer, UUID messageId, UUID senderUuid, String senderName, String message)
        implements NetworkMessage {

    public StaffChatFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(messageId, "messageId");
        Objects.requireNonNull(senderUuid, "senderUuid");
        Objects.requireNonNull(senderName, "senderName");
        Objects.requireNonNull(message, "message");
    }

    @Override
    public MessageType type() {
        return MessageType.STAFF_CHAT;
    }
}
