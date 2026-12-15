package com.uxplima.uxmessentials.teleport.domain;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.OwnCooldown;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.Nullable;

public record Destination(
        Position position,
        @Nullable PlayerRef followTarget,
        Optional<Duration> warmupOverride,
        Optional<OwnCooldown> ownCooldown) {

    public Destination {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(warmupOverride, "warmupOverride");
        Objects.requireNonNull(ownCooldown, "ownCooldown");
    }

    public static Destination at(Position position) {
        return new Destination(position, null, Optional.empty(), Optional.empty());
    }

    public static Destination at(
            Position position, Optional<Duration> warmupOverride, Optional<OwnCooldown> ownCooldown) {
        return new Destination(position, null, warmupOverride, ownCooldown);
    }

    public static Destination following(PlayerRef target, Position seed) {
        return new Destination(seed, Objects.requireNonNull(target, "target"), Optional.empty(), Optional.empty());
    }

    public Optional<PlayerRef> follow() {
        return Optional.ofNullable(followTarget);
    }

    public UUID worldUid() {
        return position.world().uid();
    }
}
