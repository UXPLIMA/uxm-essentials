package com.uxplima.uxmessentials.messaging.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.messaging.domain.MessageBody;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record RemoteAnswer(
        UUID id,
        RemoteOutcome outcome,
        PlayerRef sender,
        PlayerRef target,
        MessageBody body,
        Optional<String> afkReason) {

    public RemoteAnswer {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(afkReason, "afkReason");
    }

    static RemoteAnswer to(RemoteMessage message, RemoteOutcome outcome) {
        return new RemoteAnswer(
                message.id(), outcome, message.sender(), message.target(), message.body(), Optional.empty());
    }
}
