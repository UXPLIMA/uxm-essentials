package com.uxplima.uxmessentials.shared.adapter.outbound.api;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AsyncQueries {

    private AsyncQueries() {}

    public static <T> CompletableFuture<T> onServer(Scheduler scheduler, Supplier<T> read) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(read, "read");
        CompletableFuture<T> answer = new CompletableFuture<>();
        scheduler.onGlobal(() -> {
            try {
                answer.complete(read.get());
            } catch (RuntimeException failure) {
                answer.completeExceptionally(failure);
            }
        });
        return answer;
    }

    public static <T> CompletableFuture<T> onPlayer(Scheduler scheduler, PlayerRef who, Supplier<T> read, T gone) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(read, "read");
        Objects.requireNonNull(gone, "gone");
        CompletableFuture<T> answer = new CompletableFuture<>();
        scheduler.onEntity(
                who,
                () -> {
                    try {
                        answer.complete(read.get());
                    } catch (RuntimeException failure) {
                        answer.completeExceptionally(failure);
                    }
                },
                () -> answer.complete(gone));
        return answer;
    }

    public static <T> CompletableFuture<T> supply(Scheduler scheduler, Supplier<T> read) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(read, "read");
        CompletableFuture<T> answer = new CompletableFuture<>();
        scheduler.async(() -> {
            try {
                answer.complete(read.get());
            } catch (RuntimeException failure) {
                answer.completeExceptionally(failure);
            }
        });
        return answer;
    }
}
