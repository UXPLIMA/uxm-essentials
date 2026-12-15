package com.uxplima.uxmessentials.teleport.application;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.teleport.domain.BiomeName;
import com.uxplima.uxmessentials.teleport.domain.RtpColumn;
import com.uxplima.uxmessentials.teleport.domain.RtpSafeLocation;
import com.uxplima.uxmessentials.teleport.domain.SafeSearchArea;
import com.uxplima.uxmessentials.teleport.domain.SearchBudget;

public final class BiomeTargetedSearch {

    private final BiomePoolSlice slice;
    private final AsyncSafeLocationFinder finder;
    private final BudgetedSafeSearch search;
    private final Supplier<SearchBudget> budget;
    private final Scheduler scheduler;
    private final Logger log;
    private final Duration reprobeInterval;
    private final int sliceLimit;

    public BiomeTargetedSearch(
            BiomePoolSlice slice,
            AsyncSafeLocationFinder finder,
            BudgetedSafeSearch search,
            Supplier<SearchBudget> budget,
            Scheduler scheduler,
            Logger log,
            Duration reprobeInterval,
            int sliceLimit) {
        this.slice = Objects.requireNonNull(slice, "slice");
        this.finder = Objects.requireNonNull(finder, "finder");
        this.search = Objects.requireNonNull(search, "search");
        this.budget = Objects.requireNonNull(budget, "budget");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.reprobeInterval = Objects.requireNonNull(reprobeInterval, "reprobeInterval");
        if (sliceLimit < 0) {
            throw new IllegalArgumentException("sliceLimit must be >= 0: " + sliceLimit);
        }
        this.sliceLimit = sliceLimit;
    }

    public CompletableFuture<Optional<RtpSafeLocation>> locate(SafeSearchArea targetedArea, BiomeName biome) {
        Objects.requireNonNull(targetedArea, "targetedArea");
        Objects.requireNonNull(biome, "biome");
        CompletableFuture<Optional<RtpSafeLocation>> result = new CompletableFuture<>();
        scheduler.async(() -> loadSlice(targetedArea, biome, result));
        return result;
    }

    private void loadSlice(SafeSearchArea area, BiomeName biome, CompletableFuture<Optional<RtpSafeLocation>> result) {
        List<RtpColumn> columns;
        try {
            columns = slice.load(area.world(), biome, sliceLimit);
        } catch (RuntimeException failure) {
            log.warn(
                    "rtp biome slice load failed for world {}: {}",
                    area.world().name(),
                    String.valueOf(failure.getMessage()));
            columns = List.of();
        }
        reprobeNext(area, new ArrayDeque<>(columns), result);
    }

    private void reprobeNext(
            SafeSearchArea area, Deque<RtpColumn> pending, CompletableFuture<Optional<RtpSafeLocation>> result) {
        RtpColumn column = pending.poll();
        if (column == null) {
            runTargetedSearch(area, result);
            return;
        }
        var ignored = finder.probeColumn(area, column.x(), column.z())
                .thenAccept(found -> onReprobed(area, pending, result, found));
    }

    private void onReprobed(
            SafeSearchArea area,
            Deque<RtpColumn> pending,
            CompletableFuture<Optional<RtpSafeLocation>> result,
            Optional<RtpSafeLocation> found) {
        if (found.isPresent()) {
            result.complete(found);
        } else if (pending.isEmpty()) {
            runTargetedSearch(area, result);
        } else {
            scheduler.asyncAfter(reprobeInterval, () -> reprobeNext(area, pending, result));
        }
    }

    private void runTargetedSearch(SafeSearchArea area, CompletableFuture<Optional<RtpSafeLocation>> result) {
        var ignored = search.search(area, budget.get()).thenAccept(result::complete);
    }
}
