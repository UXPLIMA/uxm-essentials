package com.uxplima.uxmessentials.shared.adapter.outbound.api;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AsyncActions {

    private AsyncActions() {}

    public static <T> CompletableFuture<T> perform(Scheduler scheduler, Supplier<T> write) {
        return AsyncQueries.supply(scheduler, write);
    }

    public static <T> CompletableFuture<T> onServer(Scheduler scheduler, Supplier<T> write) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(write, "write");
        CompletableFuture<T> answer = new CompletableFuture<>();
        scheduler.onGlobal(() -> {
            try {
                answer.complete(write.get());
            } catch (RuntimeException failure) {
                answer.completeExceptionally(failure);
            }
        });
        return answer;
    }

    public static <T> CompletableFuture<T> onPlayer(Scheduler scheduler, PlayerRef who, Supplier<T> write, T gone) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(write, "write");
        Objects.requireNonNull(gone, "gone");
        CompletableFuture<T> answer = new CompletableFuture<>();
        scheduler.onEntity(
                who,
                () -> {
                    try {
                        answer.complete(write.get());
                    } catch (RuntimeException failure) {
                        answer.completeExceptionally(failure);
                    }
                },
                () -> answer.complete(gone));
        return answer;
    }
}
