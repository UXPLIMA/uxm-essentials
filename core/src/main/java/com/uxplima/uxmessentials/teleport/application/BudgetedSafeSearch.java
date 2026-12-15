package com.uxplima.uxmessentials.teleport.application;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.teleport.domain.RtpSafeLocation;
import com.uxplima.uxmessentials.teleport.domain.SafeSearchArea;
import com.uxplima.uxmessentials.teleport.domain.SearchBudget;

public final class BudgetedSafeSearch {

    private final AsyncSafeLocationFinder finder;
    private final Scheduler scheduler;
    private final Clock clock;
    private final Duration retryInterval;

    public BudgetedSafeSearch(
            AsyncSafeLocationFinder finder, Scheduler scheduler, Clock clock, Duration retryInterval) {
        this.finder = Objects.requireNonNull(finder, "finder");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.retryInterval = Objects.requireNonNull(retryInterval, "retryInterval");
    }

    public CompletableFuture<Optional<RtpSafeLocation>> search(SafeSearchArea area, SearchBudget budget) {
        Objects.requireNonNull(area, "area");
        Objects.requireNonNull(budget, "budget");
        SearchState state = new SearchState(budget, clock.millis());
        CompletableFuture<Optional<RtpSafeLocation>> result = new CompletableFuture<>();
        probeOnce(area, state, result);
        return result;
    }

    private void probeOnce(
            SafeSearchArea area, SearchState state, CompletableFuture<Optional<RtpSafeLocation>> result) {
        state.recordAttempt();
        var ignored = finder.find(area).thenAccept(found -> onProbed(area, state, result, found));
    }

    private void onProbed(
            SafeSearchArea area,
            SearchState state,
            CompletableFuture<Optional<RtpSafeLocation>> result,
            Optional<RtpSafeLocation> found) {
        if (found.isPresent()) {
            result.complete(found);
        } else if (state.mayContinue(clock.millis())) {
            scheduler.asyncAfter(retryInterval, () -> probeOnce(area, state, result));
        } else {
            result.complete(Optional.empty());
        }
    }

    private static final class SearchState {

        private final SearchBudget budget;
        private final long startMillis;
        private final AtomicInteger attempts = new AtomicInteger();

        SearchState(SearchBudget budget, long startMillis) {
            this.budget = budget;
            this.startMillis = startMillis;
        }

        void recordAttempt() {
            attempts.incrementAndGet();
        }

        boolean mayContinue(long nowMillis) {
            int taken = attempts.get();
            return budget.allowsAnotherAttempt(taken, taken, nowMillis - startMillis);
        }
    }
}
