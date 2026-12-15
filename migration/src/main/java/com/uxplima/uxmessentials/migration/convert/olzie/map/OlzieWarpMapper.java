package com.uxplima.uxmessentials.migration.convert.olzie.map;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.migration.convert.essentialsx.map.WorldNameResolver;
import com.uxplima.uxmessentials.migration.convert.map.ImportedPlayerWarp;
import com.uxplima.uxmessentials.migration.convert.olzie.parse.OlzieWarpRow;
import com.uxplima.uxmessentials.playerwarps.domain.WarpAccess;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class OlzieWarpMapper {

    private static final String DEFAULT_CURRENCY = "default";

    private final WorldNameResolver worlds;

    public OlzieWarpMapper(WorldNameResolver worlds) {
        this.worlds = Objects.requireNonNull(worlds, "worlds");
    }

    public Optional<ImportedPlayerWarp> map(OlzieWarpRow row, Sidecar side) {
        Objects.requireNonNull(row, "row");
        Objects.requireNonNull(side, "side");
        Optional<UUID> owner = parseUuid(row.ownerUuid());
        String worldName = row.world();
        if (owner.isEmpty() || worldName == null) {
            return Optional.empty();
        }
        return worlds.resolve(worldName).map(world -> build(row, owner.orElseThrow(), world, side));
    }

    private ImportedPlayerWarp build(OlzieWarpRow row, UUID owner, WorldRef world, Sidecar side) {
        Optional<String> password = password(row.password());
        Position location = new Position(world, row.x(), row.y(), row.z(), row.yaw(), row.pitch());
        return new ImportedPlayerWarp(
                owner,
                Optional.empty(),
                row.name(),
                Optional.of(row.name()),
                location,
                blankToEmpty(row.category()),
                blankToEmpty(row.description()),
                blankToEmpty(row.icon()),
                access(row, password),
                password,
                BigDecimal.valueOf(row.cost()),
                DEFAULT_CURRENCY,
                BigDecimal.ZERO,
                instant(row.date()),
                Math.max(0L, row.visits()),
                side.uniqueVisitors(),
                side.ratings(),
                side.members(),
                side.whitelist(),
                side.bans(),
                side.favourites());
    }

    private static WarpAccess access(OlzieWarpRow row, Optional<String> password) {
        if (password.isPresent()) {
            return WarpAccess.PASSWORD;
        }
        if (row.whitelistEnabled()) {
            return WarpAccess.WHITELIST;
        }
        if (row.locked()) {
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

    private static Optional<UUID> parseUuid(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(raw.strip()));
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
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

    public record Sidecar(
            List<UUID> whitelist,
            List<ImportedPlayerWarp.Ban> bans,
            List<UUID> favourites,
            List<ImportedPlayerWarp.Member> members,
            List<ImportedPlayerWarp.Rating> ratings,
            int uniqueVisitors) {

        public Sidecar {
            whitelist = List.copyOf(Objects.requireNonNull(whitelist, "whitelist"));
            bans = List.copyOf(Objects.requireNonNull(bans, "bans"));
            favourites = List.copyOf(Objects.requireNonNull(favourites, "favourites"));
            members = List.copyOf(Objects.requireNonNull(members, "members"));
            ratings = List.copyOf(Objects.requireNonNull(ratings, "ratings"));
        }

        public static Sidecar empty() {
            return new Sidecar(List.of(), List.of(), List.of(), List.of(), List.of(), 0);
        }
    }
}
