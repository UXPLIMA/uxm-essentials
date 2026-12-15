package com.uxplima.uxmessentials.shared.adapter.outbound.api;

import java.util.UUID;

import com.uxplima.uxmessentials.api.view.UxmLocation;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.WorldLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ApiValues {

    private ApiValues() {}

    public static PlayerRef subject(PlayerLookup lookup, UUID playerId) {
        return lookup.findByUuid(playerId).orElseGet(() -> new PlayerRef(playerId, playerId.toString()));
    }

    public static java.util.Optional<Position> position(WorldLookup worlds, UxmLocation location) {
        java.util.Objects.requireNonNull(worlds, "worlds");
        java.util.Objects.requireNonNull(location, "location");
        return worlds.findByName(location.world())
                .map(world -> new Position(
                        world, location.x(), location.y(), location.z(), location.yaw(), location.pitch()));
    }

    public static UxmLocation location(Position position) {
        return new UxmLocation(
                position.world().name(), position.x(), position.y(), position.z(), position.yaw(), position.pitch());
    }
}
