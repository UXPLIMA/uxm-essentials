package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.application.port.HiddenPlayers;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

/**
 * A {@link HiddenPlayers} that forwards to a delegate bound at runtime: the contexts that read it wire before the one that
 * provides it, so they are built against this holder while it still answers {@link HiddenPlayers#NONE}, and the provider
 * binds the real one when it wires. If the provider is disabled the holder keeps answering {@link HiddenPlayers#NONE}.
 */
public final class MutableHiddenPlayers implements HiddenPlayers {

    private final AtomicReference<HiddenPlayers> delegate = new AtomicReference<>(HiddenPlayers.NONE);

    @Override
    public boolean hides(PlayerRef target, PlayerRef viewer) {
        return Objects.requireNonNull(delegate.get(), "delegate").hides(target, viewer);
    }

    /** Rebind to the real one; called when the providing context wires. */
    public void bind(HiddenPlayers real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
