package com.uxplima.uxmessentials.messaging.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record RemoteMail(UUID id, PlayerRef recipient, String senderName) {

    public RemoteMail {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(senderName, "senderName");
    }
}
