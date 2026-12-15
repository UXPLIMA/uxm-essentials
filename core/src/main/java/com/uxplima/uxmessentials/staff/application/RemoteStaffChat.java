package com.uxplima.uxmessentials.staff.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record RemoteStaffChat(UUID id, PlayerRef from, String message) {

    public RemoteStaffChat {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(message, "message");
    }
}
