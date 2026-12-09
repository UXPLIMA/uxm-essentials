package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.application.port.RequestIgnores;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

/**
 * A {@link RequestIgnores} that forwards to a delegate bound at runtime: the contexts that read it wire before the one that
 * provides it, so they are built against this holder while it still answers {@link RequestIgnores#NONE}, and the provider
 * binds the real one when it wires. If the provider is disabled the holder keeps answering {@link RequestIgnores#NONE}.
 */
public final class MutableRequestIgnores implements RequestIgnores {

    private final AtomicReference<RequestIgnores> delegate = new AtomicReference<>(RequestIgnores.NONE);

    @Override
    public boolean ignores(PlayerRef owner, PlayerRef other) {
        return Objects.requireNonNull(delegate.get(), "delegate").ignores(owner, other);
    }

    /** Rebind to the real one; called when the providing context wires. */
    public void bind(RequestIgnores real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
