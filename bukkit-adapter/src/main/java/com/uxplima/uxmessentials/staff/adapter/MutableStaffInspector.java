package com.uxplima.uxmessentials.staff.adapter;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.application.port.StaffInspector;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MutableStaffInspector implements StaffInspector {

    private final AtomicReference<StaffInspector> delegate = new AtomicReference<>(StaffInspector.NONE);

    @Override
    public void inspect(PlayerRef looker, PlayerRef target) {
        Objects.requireNonNull(delegate.get(), "delegate").inspect(looker, target);
    }

    public void bind(StaffInspector real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
