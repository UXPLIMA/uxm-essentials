package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PlayerWarpRepositoryHandle {

    private final AtomicReference<@Nullable PlayerWarpRepository> ref = new AtomicReference<>();

    public void bind(PlayerWarpRepository repository) {
        ref.set(repository);
    }

    public @Nullable PlayerWarpRepository get() {
        return ref.get();
    }
}
