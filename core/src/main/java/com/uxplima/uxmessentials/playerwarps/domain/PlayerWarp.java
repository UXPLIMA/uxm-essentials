package com.uxplima.uxmessentials.playerwarps.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.OwnCooldown;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.warps.domain.WarpCost;

public record PlayerWarp(
        Optional<PlayerWarpId> id,
        PlayerRef owner,
        String ownerName,
        PlayerWarpName name,
        Optional<DisplayName> displayName,
        Position location,
        Optional<String> serverId,
        Optional<String> categoryId,
        Optional<WarpDescription> description,
        Optional<IconSpec> icon,
        WarpAccess access,
        boolean passwordSet,
        WarpStatus status,
        WarpCost price,
        WarpEarnings earnings,
        RatingSummary ratings,
        VisitSummary visits,
        int favouriteCount,
        Optional<Sponsorship> sponsorship,
        Optional<RentState> rent,
        WarpEffects effects,
        WarpTimingOverrides timing,
        Instant createdAt,
        Instant updatedAt) {

    public PlayerWarp {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(ownerName, "ownerName");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(serverId, "serverId");
        Objects.requireNonNull(categoryId, "categoryId");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(access, "access");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(earnings, "earnings");
        Objects.requireNonNull(ratings, "ratings");
        Objects.requireNonNull(visits, "visits");
        Objects.requireNonNull(sponsorship, "sponsorship");
        Objects.requireNonNull(rent, "rent");
        Objects.requireNonNull(effects, "effects");
        Objects.requireNonNull(timing, "timing");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (favouriteCount < 0) {
            throw new IllegalArgumentException("favourite count must not be negative: " + favouriteCount);
        }
    }

    public static PlayerWarp create(
            PlayerRef owner, String ownerName, PlayerWarpName name, Position location, Instant now) {
        return new PlayerWarp(
                Optional.empty(),
                owner,
                ownerName,
                name,
                Optional.empty(),
                location,
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                WarpAccess.PRIVATE,
                false,
                WarpStatus.ACTIVE,
                WarpCost.free(),
                WarpEarnings.zero("default"),
                RatingSummary.empty(),
                VisitSummary.empty(),
                0,
                Optional.empty(),
                Optional.empty(),
                WarpEffects.none(),
                WarpTimingOverrides.none(),
                now,
                now);
    }

    PlayerWarpBuilder toBuilder() {
        return new PlayerWarpBuilder(this);
    }

    public PlayerWarp movedTo(Position newLocation, Optional<String> onServer, Instant now) {
        Objects.requireNonNull(newLocation, "newLocation");
        Objects.requireNonNull(onServer, "onServer");
        Objects.requireNonNull(now, "now");
        return toBuilder()
                .location(newLocation)
                .serverId(onServer)
                .updatedAt(now)
                .build();
    }

    public PlayerWarp onServer(Optional<String> onServer) {
        Objects.requireNonNull(onServer, "onServer");
        return toBuilder().serverId(onServer).build();
    }

    public PlayerWarp withAccess(WarpAccess newAccess, Instant now) {
        Objects.requireNonNull(newAccess, "newAccess");
        Objects.requireNonNull(now, "now");
        return toBuilder().access(newAccess).updatedAt(now).build();
    }

    public PlayerWarp withDisplayName(Optional<DisplayName> newDisplayName, Instant now) {
        Objects.requireNonNull(newDisplayName, "newDisplayName");
        Objects.requireNonNull(now, "now");
        return toBuilder().displayName(newDisplayName).updatedAt(now).build();
    }

    public PlayerWarp withIcon(Optional<IconSpec> newIcon, Instant now) {
        Objects.requireNonNull(newIcon, "newIcon");
        Objects.requireNonNull(now, "now");
        return toBuilder().icon(newIcon).updatedAt(now).build();
    }

    public PlayerWarp withDescription(Optional<WarpDescription> newDescription, Instant now) {
        Objects.requireNonNull(newDescription, "newDescription");
        Objects.requireNonNull(now, "now");
        return toBuilder().description(newDescription).updatedAt(now).build();
    }

    public PlayerWarp withEffects(WarpEffects newEffects, Instant now) {
        Objects.requireNonNull(newEffects, "newEffects");
        Objects.requireNonNull(now, "now");
        return toBuilder().effects(newEffects).updatedAt(now).build();
    }

    public PlayerWarp withTiming(WarpTimingOverrides newTiming, Instant now) {
        Objects.requireNonNull(newTiming, "newTiming");
        Objects.requireNonNull(now, "now");
        return toBuilder().timing(newTiming).updatedAt(now).build();
    }

    public PlayerWarp withCategoryId(Optional<String> newCategoryId, Instant now) {
        Objects.requireNonNull(newCategoryId, "newCategoryId");
        Objects.requireNonNull(now, "now");
        return toBuilder().categoryId(newCategoryId).updatedAt(now).build();
    }

    public PlayerWarp withPrice(WarpCost newPrice, Instant now) {
        Objects.requireNonNull(newPrice, "newPrice");
        Objects.requireNonNull(now, "now");
        return toBuilder().price(newPrice).updatedAt(now).build();
    }

    public PlayerWarp withStatus(WarpStatus newStatus, Instant now) {
        Objects.requireNonNull(newStatus, "newStatus");
        Objects.requireNonNull(now, "now");
        return toBuilder().status(newStatus).updatedAt(now).build();
    }

    public PlayerWarp withRent(RentState newRent, Instant now) {
        Objects.requireNonNull(newRent, "newRent");
        Objects.requireNonNull(now, "now");
        return toBuilder().rent(Optional.of(newRent)).updatedAt(now).build();
    }

    public PlayerWarp withSponsorship(Optional<Sponsorship> newSponsorship, Instant now) {
        Objects.requireNonNull(newSponsorship, "newSponsorship");
        Objects.requireNonNull(now, "now");
        return toBuilder().sponsorship(newSponsorship).updatedAt(now).build();
    }

    public PlayerWarp renamed(PlayerWarpName newName, Instant now) {
        Objects.requireNonNull(newName, "newName");
        Objects.requireNonNull(now, "now");
        return toBuilder().name(newName).updatedAt(now).build();
    }

    public PlayerWarp transferredTo(PlayerRef newOwner, String newOwnerName, Instant now) {
        Objects.requireNonNull(newOwner, "newOwner");
        Objects.requireNonNull(newOwnerName, "newOwnerName");
        Objects.requireNonNull(now, "now");
        return toBuilder()
                .owner(newOwner)
                .ownerName(newOwnerName)
                .updatedAt(now)
                .build();
    }

    public PlayerWarp withId(PlayerWarpId assignedId) {
        Objects.requireNonNull(assignedId, "assignedId");
        return toBuilder().id(Optional.of(assignedId)).build();
    }

    public Optional<OwnCooldown> ownCooldown() {
        return timing.cooldown().map(wait -> new OwnCooldown("pwarp." + stableKey(), wait));
    }

    public String stableKey() {
        PlayerWarpId stored = id.orElseThrow(() -> new IllegalStateException("an unsaved warp has no key"));
        return stored.value() + "." + createdAt.getEpochSecond();
    }
}
