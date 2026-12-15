package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record PrivateMessageAnswerFrame(
        String originServer,
        UUID messageId,
        String outcome,
        UUID senderUuid,
        String senderName,
        UUID targetUuid,
        String targetName,
        String body,
        boolean afk,
        String afkReason)
        implements NetworkMessage {

    public PrivateMessageAnswerFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(messageId, "messageId");
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(senderUuid, "senderUuid");
        Objects.requireNonNull(senderName, "senderName");
        Objects.requireNonNull(targetUuid, "targetUuid");
        Objects.requireNonNull(targetName, "targetName");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(afkReason, "afkReason");
    }

    @Override
    public MessageType type() {
        return MessageType.PRIVATE_MESSAGE_ANSWER;
    }
}
