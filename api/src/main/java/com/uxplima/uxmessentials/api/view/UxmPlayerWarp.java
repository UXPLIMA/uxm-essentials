package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record UxmPlayerWarp(
        long id,
        String name,
        Optional<String> displayName,
        UUID ownerId,
        String ownerName,
        UxmLocation location,
        Optional<String> serverId,
        Optional<String> category,
        Optional<String> description,
        Optional<String> icon,
        UxmPlayerWarpAccess access,
        boolean passwordProtected,
        UxmPlayerWarpStatus status,
        Optional<UxmMoney> price,
        double averageRating,
        int ratingCount,
        long visits,
        int uniqueVisitors,
        int favourites,
        Optional<Instant> sponsoredUntil,
        Optional<Instant> rentPaidUntil,
        Instant createdAt,
        Instant updatedAt) {

    public UxmPlayerWarp {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(ownerName, "ownerName");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(serverId, "serverId");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(access, "access");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(sponsoredUntil, "sponsoredUntil");
        Objects.requireNonNull(rentPaidUntil, "rentPaidUntil");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public String label() {
        return displayName.orElse(name);
    }

    public boolean isSponsored() {
        return sponsoredUntil.isPresent();
    }
}
