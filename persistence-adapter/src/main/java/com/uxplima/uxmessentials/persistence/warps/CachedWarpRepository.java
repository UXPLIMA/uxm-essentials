package com.uxplima.uxmessentials.persistence.warps;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.persistence.runtime.SnapshotSwap;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpName;

public final class CachedWarpRepository implements WarpRepository {

    private final WarpRepository delegate;
    private final AtomicReference<Map<String, Warp>> loaded = new AtomicReference<>();

    public CachedWarpRepository(WarpRepository delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    public Optional<Warp> find(WarpName name) {
        Objects.requireNonNull(name, "name");
        return Optional.ofNullable(index().get(name.value()));
    }

    @Override
    public List<Warp> all() {
        return List.copyOf(index().values());
    }

    @Override
    public boolean exists(WarpName name) {
        Objects.requireNonNull(name, "name");
        return index().containsKey(name.value());
    }

    @Override
    public void save(Warp warp) {
        Objects.requireNonNull(warp, "warp");
        delegate.save(warp);
        republish(next -> next.put(warp.name().value(), warp));
    }

    @Override
    public void delete(WarpName name) {
        Objects.requireNonNull(name, "name");
        delegate.delete(name);
        republish(next -> next.remove(name.value()));
    }

    @Override
    public void rate(WarpName name, java.util.UUID player, double rating) {
        delegate.rate(name, player, rating);
    }

    @Override
    public double averageRating(WarpName name) {
        return delegate.averageRating(name);
    }

    public Optional<SnapshotSwap<Warp>> reloadAll() {
        return SnapshotSwap.reload(loaded, this::loadAll);
    }

    public void invalidateAll() {
        loaded.set(null);
    }

    private Map<String, Warp> index() {
        Map<String, Warp> current = loaded.get();
        if (current != null) {
            return current;
        }
        Map<String, Warp> fresh = loadAll();
        if (loaded.compareAndSet(null, fresh)) {
            return fresh;
        }
        Map<String, Warp> winner = loaded.get();
        return winner != null ? winner : fresh;
    }

    private void republish(Consumer<Map<String, Warp>> edit) {
        while (true) {
            Map<String, Warp> current = index();
            Map<String, Warp> next = new LinkedHashMap<>(current);
            edit.accept(next);
            if (loaded.compareAndSet(current, next)) {
                return;
            }
        }
    }

    private Map<String, Warp> loadAll() {
        Map<String, Warp> byName = new LinkedHashMap<>();
        for (Warp warp : delegate.all()) {
            byName.put(warp.name().value(), warp);
        }
        return byName;
    }
}
