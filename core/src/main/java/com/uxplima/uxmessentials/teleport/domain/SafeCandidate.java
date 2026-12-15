package com.uxplima.uxmessentials.teleport.domain;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.Nullable;

public record SafeCandidate(
        Position position,
        BiomeName biome,
        boolean standingSafe,
        boolean insideClaim,
        @Nullable BlockTypeName landingBlock) {

    public SafeCandidate {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(biome, "biome");
    }

    public SafeCandidate(Position position, BiomeName biome, boolean standingSafe, boolean insideClaim) {
        this(position, biome, standingSafe, insideClaim, null);
    }

    public double x() {
        return position.x();
    }

    public double y() {
        return position.y();
    }

    public double z() {
        return position.z();
    }

    public Optional<BlockTypeName> landing() {
        return Optional.ofNullable(landingBlock);
    }
}
