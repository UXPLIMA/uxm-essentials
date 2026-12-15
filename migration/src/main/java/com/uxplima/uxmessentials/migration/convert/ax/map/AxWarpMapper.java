package com.uxplima.uxmessentials.migration.convert.ax.map;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.migration.convert.ax.parse.AxPlayer;
import com.uxplima.uxmessentials.migration.convert.ax.parse.AxWarpRow;
import com.uxplima.uxmessentials.migration.convert.essentialsx.map.WorldNameResolver;
import com.uxplima.uxmessentials.migration.convert.map.ImportedPlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.WarpAccess;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AxWarpMapper {

    private static final String DEFAULT_CURRENCY = "default";

    private final WorldNameResolver worlds;

    public AxWarpMapper(WorldNameResolver worlds) {
        this.worlds = Objects.requireNonNull(worlds, "worlds");
    }

    public Optional<ImportedPlayerWarp> map(AxWarpRow row, AxPlayer owner, Sidecar side) {
        Objects.requireNonNull(row, "row");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(side, "side");
        String worldName = row.world();
        if (worldName == null) {
            return Optional.empty();
        }
        return worlds.resolve(worldName).map(world -> build(row, owner, world, side));
    }

    private ImportedPlayerWarp build(AxWarpRow row, AxPlayer owner, WorldRef world, Sidecar side) {
        Position location = new Position(world, row.x(), row.y(), row.z(), row.yaw(), row.pitch());
        return new ImportedPlayerWarp(
                UUID.fromString(owner.uuid()),
                Optional.of(owner.name()),
                row.name(),
                Optional.of(row.name()),
                location,
                Optional.ofNullable(row.category()),
                Optional.ofNullable(row.description()),
                Optional.ofNullable(row.material()),
                access(row.access()),
                Optional.empty(),
                BigDecimal.valueOf(row.price()),
                DEFAULT_CURRENCY,
                BigDecimal.valueOf(row.earnedMoney()),
                Instant.ofEpochMilli(row.created()),
                side.visits(),
                side.uniqueVisitors(),
                side.ratings(),
                List.of(),
                side.whitelist(),
                side.bans(),
                side.favourites());
    }

    private static WarpAccess access(int ordinal) {
        return switch (ordinal) {
            case 0 -> WarpAccess.PUBLIC;
            case 1 -> WarpAccess.WHITELIST;
            default -> WarpAccess.PRIVATE;
        };
    }

    public record Sidecar(
            List<UUID> whitelist,
            List<ImportedPlayerWarp.Ban> bans,
            List<UUID> favourites,
            List<ImportedPlayerWarp.Rating> ratings,
            long visits,
            int uniqueVisitors) {

        public Sidecar {
            whitelist = List.copyOf(Objects.requireNonNull(whitelist, "whitelist"));
            bans = List.copyOf(Objects.requireNonNull(bans, "bans"));
            favourites = List.copyOf(Objects.requireNonNull(favourites, "favourites"));
            ratings = List.copyOf(Objects.requireNonNull(ratings, "ratings"));
        }

        public static Sidecar empty() {
            return new Sidecar(List.of(), List.of(), List.of(), List.of(), 0L, 0);
        }
    }
}
