package com.uxplima.uxmessentials.holograms.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.holograms.application.port.HologramView;
import com.uxplima.uxmessentials.holograms.application.port.LinkedNpcLocator;
import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.shared.domain.LocalServer;

public final class ScopedHologramView implements HologramView {

    private final HologramView delegate;
    private final LocalServer local;
    private final LinkedNpcLocator npcs;

    public ScopedHologramView(HologramView delegate, LocalServer local, LinkedNpcLocator npcs) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.local = Objects.requireNonNull(local, "local");
        this.npcs = Objects.requireNonNull(npcs, "npcs");
    }

    @Override
    public void render(Hologram hologram) {
        Objects.requireNonNull(hologram, "hologram");
        String linked = hologram.linkedNpcName();
        if (hologram.shownOn(local) && (linked == null || npcs.shownHere(linked))) {
            delegate.render(hologram);
        } else {
            delegate.despawn(hologram.name());
        }
    }

    @Override
    public void despawn(HologramName name) {
        delegate.despawn(name);
    }

    @Override
    public void applyManualViewer(HologramName name, UUID viewer, boolean visible) {
        delegate.applyManualViewer(name, viewer, visible);
    }
}
