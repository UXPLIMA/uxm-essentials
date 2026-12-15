package com.uxplima.uxmessentials.shared.application.hop;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.OwnCooldown;
import com.uxplima.uxmessentials.shared.domain.Position;

public record HopDeparture(
        HopKind kind,
        String target,
        String targetServer,
        String label,
        Position destination,
        Optional<OwnCooldown> cooldown) {

    public HopDeparture {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(targetServer, "targetServer");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(cooldown, "cooldown");
    }
}
