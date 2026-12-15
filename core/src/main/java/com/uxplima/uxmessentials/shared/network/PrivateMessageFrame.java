package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record PrivateMessageFrame(
        String originServer,
        UUID messageId,
        String targetServer,
        UUID senderUuid,
        String senderName,
        int senderSeeLevel,
        UUID targetUuid,
        String targetName,
        String body,
        boolean reply)
        implements NetworkMessage {

    public PrivateMessageFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(messageId, "messageId");
        Objects.requireNonNull(targetServer, "targetServer");
        Objects.requireNonNull(senderUuid, "senderUuid");
        Objects.requireNonNull(senderName, "senderName");
        Objects.requireNonNull(targetUuid, "targetUuid");
        Objects.requireNonNull(targetName, "targetName");
        Objects.requireNonNull(body, "body");
    }

    @Override
    public MessageType type() {
        return MessageType.PRIVATE_MESSAGE;
    }
}
