package com.uxplima.uxmessentials.economy.adapter.outbound;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EntityHandoff<T> {

    public interface Outcomes {

        void timedOut();

        void failed(Throwable failure);
    }

    private static final int WAITING = 0;
    private static final int RUNNING = 1;
    private static final int ABANDONED = 2;

    private final AtomicInteger state = new AtomicInteger(WAITING);
    private final CompletableFuture<T> result = new CompletableFuture<>();

    public void run(Supplier<T> work) {
        Objects.requireNonNull(work, "work");
        if (!state.compareAndSet(WAITING, RUNNING)) {
            return;
        }
        try {
            result.complete(work.get());
        } catch (Throwable failure) {
            result.completeExceptionally(failure);
            if (failure instanceof Error error) {
                throw error;
            }
        }
    }

    public void retire(T fallback) {
        if (state.compareAndSet(WAITING, ABANDONED)) {
            result.complete(fallback);
        }
    }

    public T await(Duration timeout, T fallback, Outcomes outcomes) {
        Objects.requireNonNull(timeout, "timeout");
        Objects.requireNonNull(outcomes, "outcomes");
        try {
            return result.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException timeoutReached) {
            if (state.compareAndSet(WAITING, ABANDONED)) {
                outcomes.timedOut();
                return fallback;
            }
            return settled(fallback, outcomes);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            if (state.compareAndSet(WAITING, ABANDONED)) {
                return fallback;
            }
            return settled(fallback, outcomes);
        } catch (ExecutionException failure) {
            outcomes.failed(failure.getCause() == null ? failure : failure.getCause());
            return fallback;
        }
    }

    private T settled(T fallback, Outcomes outcomes) {
        try {
            return result.join();
        } catch (RuntimeException failure) {
            outcomes.failed(failure.getCause() == null ? failure : failure.getCause());
            return fallback;
        }
    }
}
