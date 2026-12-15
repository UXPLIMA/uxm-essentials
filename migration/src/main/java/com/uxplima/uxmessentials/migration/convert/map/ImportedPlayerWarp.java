package com.uxplima.uxmessentials.migration.convert.map;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.playerwarps.domain.WarpAccess;
import com.uxplima.uxmessentials.playerwarps.domain.WarpRole;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ImportedPlayerWarp(
        UUID owner,
        Optional<String> ownerName,
        String name,
        Optional<String> displayName,
        Position location,
        Optional<String> categoryId,
        Optional<String> description,
        Optional<String> icon,
        WarpAccess access,
        Optional<String> plaintextPassword,
        BigDecimal price,
        String currencyId,
        BigDecimal earnedMoney,
        Instant createdAt,
        long visits,
        int uniqueVisitors,
        List<Rating> ratings,
        List<Member> members,
        List<UUID> whitelist,
        List<Ban> bans,
        List<UUID> favourites) {

    public ImportedPlayerWarp {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(ownerName, "ownerName");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(categoryId, "categoryId");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(access, "access");
        Objects.requireNonNull(plaintextPassword, "plaintextPassword");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(currencyId, "currencyId");
        Objects.requireNonNull(earnedMoney, "earnedMoney");
        Objects.requireNonNull(createdAt, "createdAt");
        if (visits < 0) {
            throw new IllegalArgumentException("visits must not be negative: " + visits);
        }
        if (uniqueVisitors < 0) {
            throw new IllegalArgumentException("unique visitors must not be negative: " + uniqueVisitors);
        }
        ratings = List.copyOf(Objects.requireNonNull(ratings, "ratings"));
        members = List.copyOf(Objects.requireNonNull(members, "members"));
        whitelist = List.copyOf(Objects.requireNonNull(whitelist, "whitelist"));
        bans = List.copyOf(Objects.requireNonNull(bans, "bans"));
        favourites = List.copyOf(Objects.requireNonNull(favourites, "favourites"));
    }

    public record Rating(UUID player, int stars, Instant at) {
        public Rating {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(at, "at");
        }
    }

    public record Member(UUID player, WarpRole role, Instant at) {
        public Member {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(role, "role");
            Objects.requireNonNull(at, "at");
        }
    }

    public record Ban(
            UUID player, Optional<Instant> until, Optional<String> reason, Optional<UUID> bannedBy, Instant at) {
        public Ban {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(until, "until");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(bannedBy, "bannedBy");
            Objects.requireNonNull(at, "at");
        }
    }
}
