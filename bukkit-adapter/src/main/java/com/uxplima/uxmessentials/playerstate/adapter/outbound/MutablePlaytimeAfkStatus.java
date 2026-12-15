package com.uxplima.uxmessentials.playerstate.adapter.outbound;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.playerstate.application.port.AfkStatus;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MutablePlaytimeAfkStatus implements AfkStatus {

    private final AtomicReference<AfkStatus> delegate = new AtomicReference<>(AfkStatus.NEVER);

    @Override
    public boolean isAfk(PlayerRef who) {
        return Objects.requireNonNull(delegate.get(), "delegate").isAfk(who);
    }

    public void bind(AfkStatus real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
