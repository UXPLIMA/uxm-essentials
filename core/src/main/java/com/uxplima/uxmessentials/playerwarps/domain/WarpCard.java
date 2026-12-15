package com.uxplima.uxmessentials.playerwarps.domain;

import java.math.BigDecimal;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public record WarpCard(
        PlayerWarpId id,
        String name,
        @Nullable String displayName,
        String ownerName,
        String world,
        @Nullable String server,
        @Nullable String category,
        @Nullable String icon,
        long visits,
        int uniqueVisitors,
        double ratingAvg,
        int ratingCount,
        int favourites,
        BigDecimal price,
        String currency,
        WarpAccess access,
        boolean sponsored,
        boolean viewerFavourited) {

    public WarpCard {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(ownerName, "ownerName");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(access, "access");
    }
}
