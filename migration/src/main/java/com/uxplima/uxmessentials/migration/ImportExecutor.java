package com.uxplima.uxmessentials.migration;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ImportExecutor implements AutoCloseable {

    public static final int WRITERS = 4;

    public static final int QUEUE_CAPACITY = 1_000;

    public static final int BATCH = 500;

    private final ThreadPoolExecutor pool = new ThreadPoolExecutor(
            WRITERS,
            WRITERS,
            0L,
            TimeUnit.MILLISECONDS,
            new LinkedBlockingQueue<>(QUEUE_CAPACITY),
            new ThreadPoolExecutor.CallerRunsPolicy());

    public void submitBatch(List<ImportRecord> batch, BatchSink sink) {
        Objects.requireNonNull(batch, "batch");
        Objects.requireNonNull(sink, "sink");
        List<ImportRecord> snapshot = List.copyOf(batch);
        pool.execute(() -> sink.write(snapshot));
    }

    public boolean awaitQuiescence(long timeout, TimeUnit unit) throws InterruptedException {
        pool.shutdown();
        return pool.awaitTermination(timeout, unit);
    }

    @Override
    public void close() {
        pool.shutdown();
    }

    @FunctionalInterface
    public interface BatchSink {
        void write(List<ImportRecord> batch);
    }
}
