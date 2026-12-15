package com.uxplima.uxmessentials.staff.adapter;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.application.port.StaffVanish;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MutableStaffVanish implements StaffVanish {

    private final AtomicReference<StaffVanish> delegate = new AtomicReference<>(StaffVanish.NONE);

    @Override
    public void setVanished(PlayerRef who, boolean vanished) {
        Objects.requireNonNull(delegate.get(), "delegate").setVanished(who, vanished);
    }

    @Override
    public boolean isVanished(PlayerRef who) {
        return Objects.requireNonNull(delegate.get(), "delegate").isVanished(who);
    }

    public void bind(StaffVanish real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
