package com.uxplima.uxmessentials.staff.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record StaffModeExited(PlayerRef staff) implements StaffEvent {

    public StaffModeExited {
        Objects.requireNonNull(staff, "staff");
    }
}
