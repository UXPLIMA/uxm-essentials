package com.uxplima.uxmessentials.staff.adapter;

import java.util.Objects;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.application.port.StaffTeleport;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MutableStaffTeleport implements StaffTeleport {

    private final AtomicReference<StaffTeleport> delegate = new AtomicReference<>(StaffTeleport.NONE);

    @Override
    public CompletionStage<Boolean> teleportTo(PlayerRef staff, PlayerRef target) {
        return Objects.requireNonNull(delegate.get(), "delegate").teleportTo(staff, target);
    }

    @Override
    public boolean teleportElsewhere(PlayerRef staff, String target) {
        return Objects.requireNonNull(delegate.get(), "delegate").teleportElsewhere(staff, target);
    }

    public void bind(StaffTeleport real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
