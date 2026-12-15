package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class SerialWarpEdits {

    private final Scheduler scheduler;
    private final Map<String, CompletableFuture<Void>> tails = new ConcurrentHashMap<>();

    SerialWarpEdits(Scheduler scheduler) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    void run(String key, Runnable edit) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(edit, "edit");
        CompletableFuture<Void> done = new CompletableFuture<>();
        CompletableFuture<Void> previous = tails.put(key, done);
        Runnable step = () -> {
            try {
                edit.run();
            } finally {
                settle(key, done);
            }
        };
        if (previous == null) {
            offTick(key, done, step);
        } else {
            var unused = previous.whenComplete((ignored, failure) -> offTick(key, done, step));
        }
    }

    private void offTick(String key, CompletableFuture<Void> done, Runnable step) {
        try {
            scheduler.async(step);
        } catch (RuntimeException refused) {
            settle(key, done);
        }
    }

    private void settle(String key, CompletableFuture<Void> done) {
        tails.remove(key, done);
        done.complete(null);
    }
}
