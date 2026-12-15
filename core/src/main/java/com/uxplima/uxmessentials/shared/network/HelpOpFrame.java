package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record HelpOpFrame(String originServer, UUID requestId, UUID requesterUuid, String requesterName, String body)
        implements NetworkMessage {

    public HelpOpFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(requestId, "requestId");
        Objects.requireNonNull(requesterUuid, "requesterUuid");
        Objects.requireNonNull(requesterName, "requesterName");
        Objects.requireNonNull(body, "body");
    }

    @Override
    public MessageType type() {
        return MessageType.HELP_OP;
    }
}
