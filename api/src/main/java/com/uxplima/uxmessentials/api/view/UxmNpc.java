package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record UxmNpc(
        String name,
        UxmLocation location,
        String entityType,
        Optional<String> displayName,
        boolean nameHidden,
        Optional<String> clickCommand,
        int actions,
        boolean lookAtPlayer,
        boolean glowing,
        boolean skinned,
        Optional<UUID> ownerId,
        Instant createdAt) {

    public UxmNpc {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(clickCommand, "clickCommand");
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public boolean isPlayer() {
        return "PLAYER".equals(entityType);
    }
}
