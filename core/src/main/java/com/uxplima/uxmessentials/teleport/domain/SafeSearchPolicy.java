package com.uxplima.uxmessentials.teleport.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.uxmessentials.shared.domain.Result;

public record SafeSearchPolicy(
        Set<BiomeName> excludedBiomes, Set<BlockTypeName> avoidBlocks, YBand yBand, boolean avoidProtected) {

    public SafeSearchPolicy {
        Objects.requireNonNull(excludedBiomes, "excludedBiomes");
        Objects.requireNonNull(avoidBlocks, "avoidBlocks");
        Objects.requireNonNull(yBand, "yBand");
        excludedBiomes = Set.copyOf(excludedBiomes);
        avoidBlocks = Set.copyOf(avoidBlocks);
    }

    public SafeSearchPolicy(Set<BiomeName> excludedBiomes, boolean avoidProtected) {
        this(excludedBiomes, Set.of(), YBand.unbounded(), avoidProtected);
    }

    public static SafeSearchPolicy permissive() {
        return new SafeSearchPolicy(Set.of(), Set.of(), YBand.unbounded(), false);
    }

    public Result<RtpSafeLocation, SafeRejection> accept(
            SafeSearchArea area, SafeCandidate candidate, Instant validatedAt) {
        Objects.requireNonNull(area, "area");
        Objects.requireNonNull(candidate, "candidate");
        Objects.requireNonNull(validatedAt, "validatedAt");
        Optional<SafeRejection> rejection = firstFailure(area, candidate);
        if (rejection.isPresent()) {
            return Result.err(rejection.get());
        }
        double radius = area.radiusOf(candidate.x(), candidate.z());
        return Result.ok(new RtpSafeLocation(candidate.position(), radius, candidate.biome(), validatedAt));
    }

    private Optional<SafeRejection> firstFailure(SafeSearchArea area, SafeCandidate candidate) {
        if (!area.contains(candidate.x(), candidate.z())) {
            return Optional.of(SafeRejection.OUT_OF_BOUNDS);
        }
        if (!yBand.contains(candidate.y())) {
            return Optional.of(SafeRejection.OUT_OF_Y_BAND);
        }
        if (excludedBiomes.contains(candidate.biome())) {
            return Optional.of(SafeRejection.EXCLUDED_BIOME);
        }
        if (biomeMismatch(area, candidate)) {
            return Optional.of(SafeRejection.BIOME_MISMATCH);
        }
        if (!candidate.standingSafe()) {
            return Optional.of(SafeRejection.UNSAFE_GROUND);
        }
        if (landsOnAvoidedBlock(candidate)) {
            return Optional.of(SafeRejection.AVOIDED_BLOCK);
        }
        if (avoidProtected && candidate.insideClaim()) {
            return Optional.of(SafeRejection.INSIDE_CLAIM);
        }
        return Optional.empty();
    }

    private boolean landsOnAvoidedBlock(SafeCandidate candidate) {
        return candidate.landing().map(avoidBlocks::contains).orElse(false);
    }

    private static boolean biomeMismatch(SafeSearchArea area, SafeCandidate candidate) {
        return area.targetBiomeName()
                .map(target -> !target.equals(candidate.biome()))
                .orElse(false);
    }

    public boolean excludes(BiomeName biome) {
        return excludedBiomes.contains(Objects.requireNonNull(biome, "biome"));
    }
}
