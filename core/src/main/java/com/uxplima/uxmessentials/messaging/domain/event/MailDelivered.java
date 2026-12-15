package com.uxplima.uxmessentials.messaging.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.messaging.domain.MailSender;
import com.uxplima.uxmessentials.messaging.domain.MessageBody;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record MailDelivered(PlayerRef recipient, MailSender sender, MessageBody body, Instant sentAt)
        implements MessagingEvent {

    public MailDelivered {
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(sentAt, "sentAt");
    }
}
