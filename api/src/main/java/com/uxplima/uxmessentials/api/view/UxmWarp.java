package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record UxmWarp(
        String name,
        UxmLocation location,
        UUID ownerId,
        String ownerName,
        Instant createdAt,
        Optional<UxmMoney> cost,
        Optional<String> requiredPermission,
        long visitors,
        boolean locked,
        boolean passwordProtected,
        Optional<String> category,
        Optional<String> icon) {

    public UxmWarp {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(ownerName, "ownerName");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(cost, "cost");
        Objects.requireNonNull(requiredPermission, "requiredPermission");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(icon, "icon");
    }

    public boolean isFree() {
        return cost.isEmpty();
    }
}
