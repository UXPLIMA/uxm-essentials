package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record UxmHome(
        UUID ownerId,
        int slot,
        UxmLocation location,
        Optional<String> label,
        Optional<String> icon,
        boolean isPublic,
        Instant createdAt,
        Instant updatedAt) {

    public UxmHome {
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (slot < 0) {
            throw new IllegalArgumentException("home slot must not be negative: " + slot);
        }
    }

    public int slotNumber() {
        return slot + 1;
    }

    public String displayName() {
        return label.orElseGet(() -> Integer.toString(slotNumber()));
    }
}
