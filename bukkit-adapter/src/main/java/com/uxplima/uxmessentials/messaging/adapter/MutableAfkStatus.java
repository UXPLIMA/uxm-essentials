package com.uxplima.uxmessentials.messaging.adapter;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.messaging.application.port.AfkStatus;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MutableAfkStatus implements AfkStatus {

    private final AtomicReference<AfkStatus> delegate = new AtomicReference<>(AfkStatus.NEVER);

    @Override
    public Optional<String> afkReasonOf(PlayerRef who) {
        return Objects.requireNonNull(delegate.get(), "delegate").afkReasonOf(who);
    }

    public void bind(AfkStatus real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
