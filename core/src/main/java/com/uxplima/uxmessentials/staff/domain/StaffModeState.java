package com.uxplima.uxmessentials.staff.domain;

import java.util.Objects;

public record StaffModeState(boolean active, String modeName) {

    public StaffModeState {
        Objects.requireNonNull(modeName, "modeName");
        if (modeName.isBlank()) {
            throw new IllegalArgumentException("modeName must not be blank");
        }
    }
}
