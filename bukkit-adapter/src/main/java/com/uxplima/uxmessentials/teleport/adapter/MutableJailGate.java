package com.uxplima.uxmessentials.teleport.adapter;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.port.JailGate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MutableJailGate implements JailGate {

    private final AtomicReference<JailGate> delegate = new AtomicReference<>(JailGate.NEVER);

    @Override
    public boolean isJailed(PlayerRef who) {
        return Objects.requireNonNull(delegate.get(), "delegate").isJailed(who);
    }

    @Override
    public boolean isFrozen(PlayerRef who) {
        return Objects.requireNonNull(delegate.get(), "delegate").isFrozen(who);
    }

    public void bind(JailGate real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
