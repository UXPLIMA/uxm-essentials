package com.uxplima.uxmessentials.messaging.adapter;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.messaging.application.port.MuteAnswer;
import com.uxplima.uxmessentials.messaging.application.port.MutePolicy;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MutableMutePolicy implements MutePolicy {

    private final AtomicReference<MutePolicy> delegate = new AtomicReference<>(MutePolicy.NEVER);

    @Override
    public MuteAnswer check(PlayerRef who) {
        return Objects.requireNonNull(delegate.get(), "delegate").check(who);
    }

    public void bind(MutePolicy real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
