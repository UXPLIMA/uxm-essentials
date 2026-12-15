package com.uxplima.uxmessentials.migration.adapter;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.holograms.application.port.HologramView;
import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class RenderingHologramRepository implements HologramRepository {

    private final HologramRepository delegate;
    private final HologramView renderer;
    private final Logger log;

    RenderingHologramRepository(HologramRepository delegate, HologramView renderer, Logger log) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.renderer = Objects.requireNonNull(renderer, "renderer");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public Optional<Hologram> find(HologramName name) {
        return delegate.find(name);
    }

    @Override
    public List<Hologram> all() {
        return delegate.all();
    }

    @Override
    public boolean exists(HologramName name) {
        return delegate.exists(name);
    }

    @Override
    public void save(Hologram hologram) {
        delegate.save(hologram);
        draw(hologram.name(), () -> renderer.render(hologram));
    }

    @Override
    public void delete(HologramName name) {
        delegate.delete(name);
        draw(name, () -> renderer.despawn(name));
    }

    @Override
    public Set<UUID> manualViewers(HologramName name) {
        return delegate.manualViewers(name);
    }

    @Override
    public void showTo(HologramName name, UUID viewer) {
        delegate.showTo(name, viewer);
        draw(name, () -> renderer.applyManualViewer(name, viewer, true));
    }

    @Override
    public void hideFrom(HologramName name, UUID viewer) {
        delegate.hideFrom(name, viewer);
        draw(name, () -> renderer.applyManualViewer(name, viewer, false));
    }

    @Override
    public Set<UUID> blacklisted(HologramName name) {
        return delegate.blacklisted(name);
    }

    @Override
    public void addToBlacklist(HologramName name, UUID viewer) {
        delegate.addToBlacklist(name, viewer);
    }

    @Override
    public void removeFromBlacklist(HologramName name, UUID viewer) {
        delegate.removeFromBlacklist(name, viewer);
    }

    private void draw(HologramName name, Runnable drawing) {
        try {
            drawing.run();
        } catch (RuntimeException failure) {
            log.warn("imported hologram {} is stored but could not be drawn: {}", name.value(), failure.toString());
        }
    }
}
