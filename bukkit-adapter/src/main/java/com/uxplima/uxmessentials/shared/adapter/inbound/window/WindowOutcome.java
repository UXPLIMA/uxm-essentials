package com.uxplima.uxmessentials.shared.adapter.inbound.window;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WindowOutcome {

    private enum State {
        PENDING,
        SHOWN,
        REFUSED
    }

    private final AtomicReference<State> state = new AtomicReference<>(State.PENDING);
    private final Runnable onShown;
    private final Runnable onRefused;
    private final BooleanSupplier ruledOut;

    public WindowOutcome(Runnable onShown, Runnable onRefused) {
        this(onShown, onRefused, () -> false);
    }

    public WindowOutcome(Runnable onShown, Runnable onRefused, BooleanSupplier ruledOut) {
        this.onShown = Objects.requireNonNull(onShown, "onShown");
        this.onRefused = Objects.requireNonNull(onRefused, "onRefused");
        this.ruledOut = Objects.requireNonNull(ruledOut, "ruledOut");
    }

    public boolean asked(boolean deferred, boolean showing) {
        return deferred || settle(showing);
    }

    public boolean mayOpen() {
        return state.get() != State.REFUSED && !ruledOut.getAsBoolean();
    }

    public boolean shown() {
        if (ruledOut.getAsBoolean()) {
            refused();
            return false;
        }
        if (state.compareAndSet(State.PENDING, State.SHOWN)) {
            onShown.run();
        }
        return state.get() == State.SHOWN;
    }

    public void refused() {
        if (state.compareAndSet(State.PENDING, State.REFUSED)) {
            onRefused.run();
        }
    }

    public boolean decided() {
        return state.get() != State.PENDING;
    }

    public boolean settle(boolean showing) {
        if (showing) {
            return shown();
        }
        refused();
        return true;
    }
}
