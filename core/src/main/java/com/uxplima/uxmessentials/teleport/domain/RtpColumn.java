package com.uxplima.uxmessentials.teleport.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.Nullable;

public record RtpColumn(
        WorldRef world, int x, int z, @Nullable BiomeName biome, Instant validatedAt) {

    public RtpColumn {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(validatedAt, "validatedAt");
    }

    public RtpColumn(WorldRef world, int x, int z, Instant validatedAt) {
        this(world, x, z, null, validatedAt);
    }

    public static RtpColumn of(RtpSafeLocation location) {
        Objects.requireNonNull(location, "location");
        return new RtpColumn(
                location.world(),
                location.position().blockX(),
                location.position().blockZ(),
                location.biome(),
                location.validatedAt());
    }

    public Optional<BiomeName> biomeName() {
        return Optional.ofNullable(biome);
    }
}
