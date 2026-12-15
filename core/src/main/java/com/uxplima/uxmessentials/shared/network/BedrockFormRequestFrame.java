package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record BedrockFormRequestFrame(String originServer, UUID player, long requestId, String form)
        implements NetworkMessage {

    public BedrockFormRequestFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(form, "form");
    }

    @Override
    public MessageType type() {
        return MessageType.BEDROCK_FORM_REQUEST;
    }
}
