package com.uxplima.uxmessentials.api.view;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record UxmVault(UUID ownerId, int index, Optional<String> displayName, Optional<String> icon) {

    public UxmVault {
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(icon, "icon");
        if (index < 1) {
            throw new IllegalArgumentException("vault numbers count from one: " + index);
        }
    }

    public String label() {
        return displayName.orElseGet(() -> Integer.toString(index));
    }
}
