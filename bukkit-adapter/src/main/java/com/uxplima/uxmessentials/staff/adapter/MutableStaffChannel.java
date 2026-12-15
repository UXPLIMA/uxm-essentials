package com.uxplima.uxmessentials.staff.adapter;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.application.port.StaffChannel;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MutableStaffChannel implements StaffChannel {

    private final AtomicReference<StaffChannel> delegate = new AtomicReference<>(StaffChannel.NONE);

    @Override
    public void send(PlayerRef from, List<PlayerRef> recipients, String message) {
        Objects.requireNonNull(delegate.get(), "delegate").send(from, recipients, message);
    }

    @Override
    public void sendRemote(String server, PlayerRef from, List<PlayerRef> recipients, String message) {
        Objects.requireNonNull(delegate.get(), "delegate").sendRemote(server, from, recipients, message);
    }

    @Override
    public List<PlayerRef> onlineStaff() {
        return Objects.requireNonNull(delegate.get(), "delegate").onlineStaff();
    }

    public void bind(StaffChannel real) {
        delegate.set(Objects.requireNonNull(real, "real"));
    }
}
