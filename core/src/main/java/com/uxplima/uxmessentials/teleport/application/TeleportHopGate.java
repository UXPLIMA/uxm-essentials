package com.uxplima.uxmessentials.teleport.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.hop.HopDeparture;
import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.application.hop.port.HopGate;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;

public final class TeleportHopGate implements HopGate {

    private final TeleportEngine engine;

    public TeleportHopGate(TeleportEngine engine) {
        this.engine = Objects.requireNonNull(engine, "engine");
    }

    @Override
    public boolean admits(PlayerRef who, HopDeparture departure) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(departure, "departure");
        if (departure.kind() == HopKind.PLAYER_REQUEST) {
            return engine.gateAcceptedRequest(who).isOk();
        }
        Optional<TeleportKind> kind = teleportKindOf(departure.kind());
        if (kind.isEmpty()) {
            return true;
        }
        Destination destination = Destination.at(departure.destination(), Optional.empty(), departure.cooldown());
        return engine.gateHop(who, destination, kind.get()).isOk();
    }

    static Optional<TeleportKind> teleportKindOf(HopKind kind) {
        return switch (kind) {
            case WARP, PLAYER_WARP -> Optional.of(TeleportKind.WARP);
            case HOME -> Optional.of(TeleportKind.HOME);
            case WORLD -> Optional.of(TeleportKind.SPAWN);
            case PLAYER_REQUEST -> Optional.of(TeleportKind.REQUEST);
            case PLAYER_STAFF, JAIL -> Optional.empty();
            case UNKNOWN -> Optional.empty();
        };
    }
}
