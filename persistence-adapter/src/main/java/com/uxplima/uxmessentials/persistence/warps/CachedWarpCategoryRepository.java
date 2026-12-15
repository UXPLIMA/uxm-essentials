package com.uxplima.uxmessentials.persistence.warps;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.persistence.runtime.SnapshotSwap;
import com.uxplima.uxmessentials.warps.application.port.WarpCategoryRepository;
import com.uxplima.uxmessentials.warps.domain.WarpCategory;

public final class CachedWarpCategoryRepository implements WarpCategoryRepository {

    private final WarpCategoryRepository delegate;
    private final AtomicReference<Map<String, WarpCategory>> loaded = new AtomicReference<>();

    public CachedWarpCategoryRepository(WarpCategoryRepository delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    public Optional<WarpCategory> find(String id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(index().get(id));
    }

    @Override
    public List<WarpCategory> all() {
        return List.copyOf(index().values());
    }

    @Override
    public void save(WarpCategory category) {
        Objects.requireNonNull(category, "category");
        delegate.save(category);
        republish(next -> next.put(category.id(), category));
    }

    @Override
    public void delete(String id) {
        Objects.requireNonNull(id, "id");
        delegate.delete(id);
        republish(next -> next.remove(id));
    }

    public Optional<SnapshotSwap<WarpCategory>> reloadAll() {
        return SnapshotSwap.reload(loaded, this::loadAll);
    }

    public void invalidateAll() {
        loaded.set(null);
    }

    private Map<String, WarpCategory> index() {
        Map<String, WarpCategory> current = loaded.get();
        if (current != null) {
            return current;
        }
        Map<String, WarpCategory> fresh = loadAll();
        if (loaded.compareAndSet(null, fresh)) {
            return fresh;
        }
        Map<String, WarpCategory> winner = loaded.get();
        return winner != null ? winner : fresh;
    }

    private void republish(Consumer<Map<String, WarpCategory>> edit) {
        while (true) {
            Map<String, WarpCategory> current = index();
            Map<String, WarpCategory> next = new LinkedHashMap<>(current);
            edit.accept(next);
            if (loaded.compareAndSet(current, next)) {
                return;
            }
        }
    }

    private Map<String, WarpCategory> loadAll() {
        Map<String, WarpCategory> byId = new LinkedHashMap<>();
        for (WarpCategory category : delegate.all()) {
            byId.put(category.id(), category);
        }
        return byId;
    }
}
