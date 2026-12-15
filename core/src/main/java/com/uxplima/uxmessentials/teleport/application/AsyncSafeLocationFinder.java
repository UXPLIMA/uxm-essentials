package com.uxplima.uxmessentials.teleport.application;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

import com.uxplima.uxmessentials.teleport.application.port.BiomeHotspots;
import com.uxplima.uxmessentials.teleport.application.port.ChunkAccess;
import com.uxplima.uxmessentials.teleport.domain.RtpSafeLocation;
import com.uxplima.uxmessentials.teleport.domain.SafeCandidate;
import com.uxplima.uxmessentials.teleport.domain.SafeSearchArea;
import com.uxplima.uxmessentials.teleport.domain.SafeSearchPolicy;

public final class AsyncSafeLocationFinder {

    private final ChunkAccess chunkAccess;
    private final SafeSearchPolicy policy;
    private final Clock clock;
    private final HotspotBiasedSampler sampler;

    public AsyncSafeLocationFinder(ChunkAccess chunkAccess, SafeSearchPolicy policy, Clock clock) {
        this(chunkAccess, policy, clock, new HotspotBiasedSampler(BiomeHotspots.NONE, 0.0, 1));
    }

    public AsyncSafeLocationFinder(
            ChunkAccess chunkAccess, SafeSearchPolicy policy, Clock clock, HotspotBiasedSampler sampler) {
        this.chunkAccess = Objects.requireNonNull(chunkAccess, "chunkAccess");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.sampler = Objects.requireNonNull(sampler, "sampler");
    }

    public CompletableFuture<Optional<RtpSafeLocation>> find(SafeSearchArea area) {
        Objects.requireNonNull(area, "area");
        double[] xz = sampler.sample(area, ThreadLocalRandom.current());
        int blockX = (int) Math.floor(xz[0]);
        int blockZ = (int) Math.floor(xz[1]);
        return probeColumn(area, blockX, blockZ);
    }

    public CompletableFuture<Optional<RtpSafeLocation>> probeColumn(SafeSearchArea area, int blockX, int blockZ) {
        Objects.requireNonNull(area, "area");
        return chunkAccess.probe(area, blockX, blockZ).thenApply(candidate -> judge(area, candidate));
    }

    private Optional<RtpSafeLocation> judge(SafeSearchArea area, Optional<SafeCandidate> candidate) {
        return candidate.flatMap(c -> policy.accept(area, c, clock.instant()).asValue());
    }
}
