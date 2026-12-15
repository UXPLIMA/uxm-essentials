package com.uxplima.uxmessentials.teleport.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.hop.HopDeparture;
import com.uxplima.uxmessentials.shared.application.hop.HopDepartures;
import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.port.RequestVisibility;

public final class PlayerHops {

    private static final char SEPARATOR = ':';

    private final Optional<HopDepartures> departures;

    public PlayerHops(Optional<HopDepartures> departures) {
        this.departures = Objects.requireNonNull(departures, "departures");
    }

    public static PlayerHops off() {
        return new PlayerHops(Optional.empty());
    }

    public boolean enabled() {
        return departures.isPresent();
    }

    public boolean admit(PlayerRef mover, HopKind kind, PlayerRef anchor, String server) {
        return admit(mover, kind, anchor, server, RequestVisibility.SEES_EVERYONE);
    }

    public boolean admit(PlayerRef mover, HopKind kind, PlayerRef anchor, String server, int seeLevel) {
        Objects.requireNonNull(mover, "mover");
        return departures.orElseThrow().admit(mover, departureOf(kind, anchor, server, seeLevel));
    }

    public void send(PlayerRef mover, HopKind kind, PlayerRef anchor, String server) {
        send(mover, kind, anchor, server, RequestVisibility.SEES_EVERYONE);
    }

    public void send(PlayerRef mover, HopKind kind, PlayerRef anchor, String server, int seeLevel) {
        Objects.requireNonNull(mover, "mover");
        departures
                .orElseThrow()
                .send(mover, departureOf(kind, anchor, server, seeLevel), Optional.empty(), Optional.empty());
    }

    static String targetOf(PlayerRef anchor, int seeLevel) {
        String target = anchor.uuid().toString() + SEPARATOR + anchor.name();
        return seeLevel == RequestVisibility.SEES_EVERYONE ? target : target + SEPARATOR + seeLevel;
    }

    static Optional<PlayerRef> anchorOf(String target) {
        String[] parts = target.split(String.valueOf(SEPARATOR), -1);
        if (parts.length < 2 || parts.length > 3 || parts[0].isEmpty() || parts[1].isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new PlayerRef(UUID.fromString(parts[0]), parts[1]));
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }

    static int seeLevelOf(String target) {
        String[] parts = target.split(String.valueOf(SEPARATOR), -1);
        if (parts.length != 3) {
            return RequestVisibility.SEES_EVERYONE;
        }
        try {
            return Integer.parseInt(parts[2]);
        } catch (NumberFormatException malformed) {
            return 0;
        }
    }

    static HopDeparture departureOf(HopKind kind, PlayerRef anchor, String server, int seeLevel) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(anchor, "anchor");
        Objects.requireNonNull(server, "server");
        if (kind != HopKind.PLAYER_REQUEST && kind != HopKind.PLAYER_STAFF) {
            throw new IllegalArgumentException("not a hop to a player: " + kind);
        }
        Position standIn = Position.of(new WorldRef(new UUID(0L, 0L), server), 0, 0, 0);
        return new HopDeparture(kind, targetOf(anchor, seeLevel), server, anchor.name(), standIn, Optional.empty());
    }
}
