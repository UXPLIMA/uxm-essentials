package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.application.port.HiddenPlayers;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class MutableHiddenPlayers implements HiddenPlayers {

    private final AtomicReference<HiddenPlayers> delegate = new AtomicReference<>(HiddenPlayers.NONE);

    @Override
    public boolean hides(PlayerRef target, PlayerRef viewer) {
        return Objects.requireNonNull(delegate.get(), "delegate").hides(target, viewer);
    }

    public void bind(HiddenPlayers real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
