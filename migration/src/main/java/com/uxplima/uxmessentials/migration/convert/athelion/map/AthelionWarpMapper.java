package com.uxplima.uxmessentials.migration.convert.athelion.map;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.migration.convert.athelion.parse.AthelionLocation;
import com.uxplima.uxmessentials.migration.convert.athelion.parse.AthelionWarp;
import com.uxplima.uxmessentials.migration.convert.essentialsx.map.WorldNameResolver;
import com.uxplima.uxmessentials.migration.convert.map.ImportedPlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.WarpAccess;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class AthelionWarpMapper {

    private static final String DEFAULT_CURRENCY = "default";

    private static final String ALL_CATEGORY = "all";

    private static final String CLOSED_STATUS = "CLOSED";

    private static final int MIN_STARS = 1;
    private static final int MAX_STARS = 5;

    private final WorldNameResolver worlds;

    public AthelionWarpMapper(WorldNameResolver worlds) {
        this.worlds = Objects.requireNonNull(worlds, "worlds");
    }

    public Optional<ImportedPlayerWarp> map(AthelionWarp warp) {
        Objects.requireNonNull(warp, "warp");
        return worlds.resolve(warp.location().world()).map(world -> build(warp, world));
    }

    private ImportedPlayerWarp build(AthelionWarp warp, WorldRef world) {
        Optional<String> password = password(warp.password());
        return new ImportedPlayerWarp(
                warp.owner(),
                Optional.empty(),
                warp.name(),
                Optional.of(warp.displayName()),
                position(world, warp.location()),
                category(warp.category()),
                blankToEmpty(warp.description()),
                Optional.empty(),
                access(password, warp.status()),
                password,
                BigDecimal.valueOf(warp.admission()),
                DEFAULT_CURRENCY,
                BigDecimal.ZERO,
                instant(warp.dateCreated()),
                warp.visits(),
                0,
                ratings(warp),
                List.of(),
                List.of(),
                bans(warp),
                List.of());
    }

    private static Position position(WorldRef world, AthelionLocation loc) {
        return new Position(world, loc.x(), loc.y(), loc.z(), loc.yaw(), loc.pitch());
    }

    private static WarpAccess access(Optional<String> password, @Nullable String status) {
        if (password.isPresent()) {
            return WarpAccess.PASSWORD;
        }
        if (status != null && status.strip().equalsIgnoreCase(CLOSED_STATUS)) {
            return WarpAccess.PRIVATE;
        }
        return WarpAccess.PUBLIC;
    }

    private static Optional<String> password(@Nullable String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String trimmed = raw.strip();
        if (trimmed.isEmpty() || trimmed.equalsIgnoreCase("null")) {
            return Optional.empty();
        }
        return Optional.of(raw);
    }

    private static Optional<String> category(@Nullable String raw) {
        Optional<String> trimmed = blankToEmpty(raw);
        return trimmed.filter(value -> !value.equalsIgnoreCase(ALL_CATEGORY));
    }

    private static List<ImportedPlayerWarp.Rating> ratings(AthelionWarp warp) {
        List<UUID> reviewers = warp.reviewers();
        int count = reviewers.size();
        if (count == 0 || warp.ratingSum() <= 0) {
            return List.of();
        }
        int base = warp.ratingSum() / count;
        int remainder = warp.ratingSum() % count;
        List<ImportedPlayerWarp.Rating> ratings = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            int stars = clampStars(base + (index < remainder ? 1 : 0));
            ratings.add(new ImportedPlayerWarp.Rating(reviewers.get(index), stars, Instant.EPOCH));
        }
        return ratings;
    }

    private static List<ImportedPlayerWarp.Ban> bans(AthelionWarp warp) {
        List<ImportedPlayerWarp.Ban> bans =
                new ArrayList<>(warp.blockedPlayers().size());
        for (UUID blocked : warp.blockedPlayers()) {
            bans.add(new ImportedPlayerWarp.Ban(
                    blocked, Optional.empty(), Optional.empty(), Optional.empty(), Instant.EPOCH));
        }
        return bans;
    }

    private static int clampStars(int stars) {
        return Math.max(MIN_STARS, Math.min(MAX_STARS, stars));
    }

    private static Optional<String> blankToEmpty(@Nullable String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String trimmed = raw.strip();
        return trimmed.isEmpty() ? Optional.empty() : Optional.of(trimmed);
    }

    private static Instant instant(long epochMillis) {
        return epochMillis > 0 ? Instant.ofEpochMilli(epochMillis) : Instant.EPOCH;
    }
}
