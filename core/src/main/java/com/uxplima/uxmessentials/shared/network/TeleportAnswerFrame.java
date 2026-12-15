package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record TeleportAnswerFrame(
        String originServer,
        UUID requestId,
        String answer,
        String toServer,
        UUID aboutUuid,
        String aboutName,
        String detail)
        implements NetworkMessage {

    public TeleportAnswerFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(requestId, "requestId");
        Objects.requireNonNull(answer, "answer");
        Objects.requireNonNull(toServer, "toServer");
        Objects.requireNonNull(aboutUuid, "aboutUuid");
        Objects.requireNonNull(aboutName, "aboutName");
        Objects.requireNonNull(detail, "detail");
    }

    @Override
    public MessageType type() {
        return MessageType.TELEPORT_ANSWER;
    }
}
