package com.uxplima.uxmessentials.messaging.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.messaging.domain.MessageBody;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record RemoteMessage(
        UUID id,
        PlayerRef sender,
        int senderSeeLevel,
        PlayerRef target,
        String targetServer,
        MessageBody body,
        boolean reply) {

    public RemoteMessage {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(targetServer, "targetServer");
        Objects.requireNonNull(body, "body");
    }
}
