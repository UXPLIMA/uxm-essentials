package com.uxplima.uxmessentials.staff.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record StaffModeEntered(PlayerRef staff) implements StaffEvent {

    public StaffModeEntered {
        Objects.requireNonNull(staff, "staff");
    }
}
