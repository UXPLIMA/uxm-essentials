package com.uxplima.uxmessentials.staff.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record StaffChatSent(PlayerRef from, String message) implements StaffEvent {

    public StaffChatSent {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(message, "message");
    }
}
