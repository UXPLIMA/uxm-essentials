package com.uxplima.uxmessentials.staff.adapter;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.application.port.StaffFreeze;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MutableStaffFreeze implements StaffFreeze {

    private final AtomicReference<StaffFreeze> delegate = new AtomicReference<>(StaffFreeze.NONE);

    @Override
    public FreezeOutcome toggle(PlayerRef actor, PlayerRef target) {
        return Objects.requireNonNull(delegate.get(), "delegate").toggle(actor, target);
    }

    @Override
    public boolean isFrozen(PlayerRef target) {
        return Objects.requireNonNull(delegate.get(), "delegate").isFrozen(target);
    }

    public void bind(StaffFreeze real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
