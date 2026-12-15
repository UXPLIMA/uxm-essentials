package com.uxplima.uxmessentials.security.adapter;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class PlayerLane {

    private static final CompletableFuture<Void> IDLE = CompletableFuture.completedFuture(null);

    private final Scheduler scheduler;
    private final Logger log;
    private final Map<UUID, CompletableFuture<Void>> tails = new ConcurrentHashMap<>();

    PlayerLane(Scheduler scheduler, Logger log) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
    }

    void run(UUID player, String event, Runnable work) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(event, "event");
        Objects.requireNonNull(work, "work");
        Runnable guarded = () -> {
            try {
                work.run();
            } catch (RuntimeException failure) {
                log.error("event=" + event + " player=" + player, failure);
            }
        };
        CompletableFuture<Void> next = tails.compute(
                player,
                (id, tail) -> (tail == null ? IDLE : tail)
                        .handle((done, failure) -> (Void) null)
                        .thenRunAsync(guarded, this::submit));
        var unused = next.whenComplete((done, failure) -> tails.remove(player, next));
    }

    private void submit(Runnable step) {
        try {
            scheduler.async(step);
        } catch (RuntimeException refused) {
            log.warn("event=security_session_write_dropped reason=scheduler_stopped");
        }
    }
}
