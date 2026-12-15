package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BoundedAwait {

    private BoundedAwait() {}

    public static <T> T get(CompletableFuture<T> future, Duration timeout, String context) {
        try {
            return future.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException stalled) {
            future.cancel(true);
            throw new IllegalStateException(context + " did not respond within " + timeout.toSeconds() + "s", stalled);
        } catch (ExecutionException failed) {
            throw new IllegalStateException(context + " failed", failed.getCause());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted awaiting " + context, interrupted);
        }
    }
}
