package com.uxplima.uxmessentials.teleport.adapter;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.port.RequestVisibility;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MutableRequestVisibility implements RequestVisibility {

    private final AtomicReference<RequestVisibility> delegate = new AtomicReference<>(RequestVisibility.EVERYONE);

    @Override
    public int seeLevel(PlayerRef viewer) {
        return Objects.requireNonNull(delegate.get(), "delegate").seeLevel(viewer);
    }

    @Override
    public boolean hides(PlayerRef target, PlayerRef viewer, int viewerSeeLevel) {
        return Objects.requireNonNull(delegate.get(), "delegate").hides(target, viewer, viewerSeeLevel);
    }

    @Override
    public boolean hiddenElsewhere(PlayerRef target, int viewerSeeLevel) {
        return Objects.requireNonNull(delegate.get(), "delegate").hiddenElsewhere(target, viewerSeeLevel);
    }

    public void bind(RequestVisibility real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
