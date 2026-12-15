package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PlayerWarpGoToHandle {

    @FunctionalInterface
    public interface GoTo {
        void teleport(PlayerRef viewer, PlayerRef owner, String name);
    }

    private record Binding(Scheduler scheduler, GoTo goTo) {}

    private final AtomicReference<@Nullable Binding> ref = new AtomicReference<>();

    public void bind(Scheduler scheduler, GoTo goTo) {
        ref.set(new Binding(Objects.requireNonNull(scheduler, "scheduler"), Objects.requireNonNull(goTo, "goTo")));
    }

    public void teleport(PlayerRef viewer, PlayerRef owner, String name) {
        Binding binding = ref.get();
        if (binding != null) {
            binding.scheduler().async(() -> binding.goTo().teleport(viewer, owner, name));
        }
    }
}
