package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import org.jspecify.annotations.NullMarked;

@NullMarked
final class QueuedOnce {

    private final AtomicBoolean waiting = new AtomicBoolean();
    private final Consumer<Runnable> submit;
    private final Runnable action;

    QueuedOnce(Consumer<Runnable> submit, Runnable action) {
        this.submit = Objects.requireNonNull(submit, "submit");
        this.action = Objects.requireNonNull(action, "action");
    }

    void request() {
        if (!waiting.compareAndSet(false, true)) {
            return;
        }
        submit.accept(() -> {
            waiting.set(false);
            action.run();
        });
    }
}
