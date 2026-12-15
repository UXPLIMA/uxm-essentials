package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record BedrockFormAnswerFrame(
        String originServer, UUID frameId, String toServer, UUID player, long requestId, String answer)
        implements NetworkMessage {

    public BedrockFormAnswerFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(frameId, "frameId");
        Objects.requireNonNull(toServer, "toServer");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(answer, "answer");
    }

    @Override
    public MessageType type() {
        return MessageType.BEDROCK_FORM_ANSWER;
    }

    @Override
    public String toString() {
        return "BedrockFormAnswerFrame[originServer=" + originServer + ", frameId=" + frameId + ", toServer=" + toServer
                + ", player=" + player + ", requestId=" + requestId + "]";
    }
}
