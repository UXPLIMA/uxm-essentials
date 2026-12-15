package com.uxplima.uxmessentials.messaging.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.messaging.domain.MessageBody;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record HelpOpRaised(PlayerRef requester, MessageBody body, Instant raisedAt) implements MessagingEvent {

    public HelpOpRaised {
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(raisedAt, "raisedAt");
    }
}
