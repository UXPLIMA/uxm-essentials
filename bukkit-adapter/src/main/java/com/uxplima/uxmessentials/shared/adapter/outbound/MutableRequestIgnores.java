package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.application.port.RequestIgnores;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class MutableRequestIgnores implements RequestIgnores {

    private final AtomicReference<RequestIgnores> delegate = new AtomicReference<>(RequestIgnores.NONE);

    @Override
    public boolean ignores(PlayerRef owner, PlayerRef other) {
        return Objects.requireNonNull(delegate.get(), "delegate").ignores(owner, other);
    }

    public void bind(RequestIgnores real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
