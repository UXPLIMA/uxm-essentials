package com.uxplima.uxmessentials.shared.application.hop.port;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.hop.HopCharge;
import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.application.hop.HopSettlement;

public record PendingHop(
        UUID player,
        HopKind kind,
        String target,
        String targetServer,
        String originServer,
        Instant requestedAt,
        Optional<HopCharge> charge,
        Optional<HopSettlement> settlement) {

    public PendingHop {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(targetServer, "targetServer");
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(requestedAt, "requestedAt");
        Objects.requireNonNull(charge, "charge");
        Objects.requireNonNull(settlement, "settlement");
    }
}
