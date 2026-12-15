package com.uxplima.uxmessentials.teleport.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.Nullable;

public record RtpSafeLocation(
        Position position, double radius, @Nullable BiomeName biome, Instant validatedAt) {

    public RtpSafeLocation {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(validatedAt, "validatedAt");
        if (!Double.isFinite(radius) || radius < 0) {
            throw new IllegalArgumentException("radius must be finite and non-negative: " + radius);
        }
    }

    public RtpSafeLocation(Position position, double radius, Instant validatedAt) {
        this(position, radius, null, validatedAt);
    }

    public Optional<BiomeName> biomeName() {
        return Optional.ofNullable(biome);
    }

    public WorldRef world() {
        return position.world();
    }

    public boolean stillWithin(SafeSearchArea area) {
        Objects.requireNonNull(area, "area");
        return radius <= area.maxRadius();
    }
}
