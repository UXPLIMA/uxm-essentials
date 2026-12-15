package com.uxplima.uxmessentials.shared.adapter.outbound.warmup;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.port.Warmups.CancelCause;
import com.uxplima.uxmessentials.shared.application.port.Warmups.WarmupHandle;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class PendingWarmup implements WarmupHandle {

    private enum State {
        PENDING,
        COMPLETED,
        CANCELLED
    }

    private final Runnable onComplete;
    private final Consumer<CancelCause> onCancel;
    private final Runnable onSuperseded;
    private final AtomicReference<State> state = new AtomicReference<>(State.PENDING);

    PendingWarmup(PlayerRef who, Runnable onComplete, Consumer<CancelCause> onCancel, Runnable onSuperseded) {
        Objects.requireNonNull(who, "who");
        this.onComplete = Objects.requireNonNull(onComplete, "onComplete");
        this.onCancel = Objects.requireNonNull(onCancel, "onCancel");
        this.onSuperseded = Objects.requireNonNull(onSuperseded, "onSuperseded");
    }

    void complete() {
        if (state.compareAndSet(State.PENDING, State.COMPLETED)) {
            onComplete.run();
        }
    }

    @Override
    public void cancel() {
        cancel(CancelCause.ABORTED);
    }

    @Override
    public void cancel(CancelCause cause) {
        Objects.requireNonNull(cause, "cause");
        if (state.compareAndSet(State.PENDING, State.CANCELLED)) {
            onCancel.accept(cause);
        }
    }

    @Override
    public void supersede() {
        if (state.compareAndSet(State.PENDING, State.CANCELLED)) {
            onSuperseded.run();
        }
    }

    @Override
    public boolean isComplete() {
        return state.get() == State.COMPLETED;
    }

    @Override
    public boolean isCancelled() {
        return state.get() == State.CANCELLED;
    }
}
