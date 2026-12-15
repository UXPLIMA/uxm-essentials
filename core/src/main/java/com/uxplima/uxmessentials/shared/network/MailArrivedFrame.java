package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record MailArrivedFrame(
        String originServer, UUID noticeId, UUID recipientUuid, String recipientName, String senderName)
        implements NetworkMessage {

    public MailArrivedFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(noticeId, "noticeId");
        Objects.requireNonNull(recipientUuid, "recipientUuid");
        Objects.requireNonNull(recipientName, "recipientName");
        Objects.requireNonNull(senderName, "senderName");
    }

    @Override
    public MessageType type() {
        return MessageType.MAIL_ARRIVED;
    }
}
