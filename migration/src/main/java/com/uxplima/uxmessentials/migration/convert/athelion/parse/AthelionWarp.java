package com.uxplima.uxmessentials.migration.convert.athelion.parse;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record AthelionWarp(
        UUID owner,
        String name,
        String displayName,
        @Nullable String description,
        AthelionLocation location,
        @Nullable String password,
        @Nullable String status,
        int admission,
        int visits,
        int ratingSum,
        List<UUID> reviewers,
        List<UUID> blockedPlayers,
        @Nullable String category,
        long dateCreated) {

    public AthelionWarp {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(location, "location");
        reviewers = List.copyOf(Objects.requireNonNull(reviewers, "reviewers"));
        blockedPlayers = List.copyOf(Objects.requireNonNull(blockedPlayers, "blockedPlayers"));
    }
}
