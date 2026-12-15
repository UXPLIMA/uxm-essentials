package com.uxplima.uxmessentials.api.audit;

import java.util.function.Consumer;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface AuditFeed {

    Subscription subscribe(Consumer<AuditEntry> listener);

    @FunctionalInterface
    interface Subscription extends AutoCloseable {
        @Override
        void close();
    }
}
