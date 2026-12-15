package com.uxplima.uxmessentials.persistence.npc;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.npc.application.port.NpcRepository;
import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.persistence.runtime.SnapshotSwap;

public final class CachedNpcRepository implements NpcRepository {

    private final NpcRepository delegate;
    private final AtomicReference<Map<String, Npc>> loaded = new AtomicReference<>();

    public CachedNpcRepository(NpcRepository delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    public Optional<Npc> find(NpcName name) {
        Objects.requireNonNull(name, "name");
        return Optional.ofNullable(index().get(name.value()));
    }

    @Override
    public List<Npc> all() {
        return List.copyOf(index().values());
    }

    @Override
    public boolean exists(NpcName name) {
        Objects.requireNonNull(name, "name");
        return index().containsKey(name.value());
    }

    @Override
    public void save(Npc npc) {
        Objects.requireNonNull(npc, "npc");
        delegate.save(npc);
        republish(next -> next.put(npc.name().value(), npc));
    }

    @Override
    public void delete(NpcName name) {
        Objects.requireNonNull(name, "name");
        delegate.delete(name);
        republish(next -> next.remove(name.value()));
    }

    public Optional<SnapshotSwap<Npc>> reloadAll() {
        return SnapshotSwap.reload(loaded, this::loadAll);
    }

    public void invalidateAll() {
        loaded.set(null);
    }

    public Optional<Npc> reload(NpcName name) {
        Objects.requireNonNull(name, "name");
        Optional<Npc> fresh = delegate.find(name);
        if (fresh.isPresent()) {
            Npc npc = fresh.get();
            republish(next -> next.put(name.value(), npc));
        } else {
            republish(next -> next.remove(name.value()));
        }
        return fresh;
    }

    private Map<String, Npc> index() {
        Map<String, Npc> current = loaded.get();
        if (current != null) {
            return current;
        }
        Map<String, Npc> fresh = loadAll();
        if (loaded.compareAndSet(null, fresh)) {
            return fresh;
        }
        Map<String, Npc> winner = loaded.get();
        return winner != null ? winner : fresh;
    }

    private void republish(Consumer<Map<String, Npc>> edit) {
        while (true) {
            Map<String, Npc> current = index();
            Map<String, Npc> next = new LinkedHashMap<>(current);
            edit.accept(next);
            if (loaded.compareAndSet(current, next)) {
                return;
            }
        }
    }

    private Map<String, Npc> loadAll() {
        Map<String, Npc> byName = new LinkedHashMap<>();
        for (Npc npc : delegate.all()) {
            byName.put(npc.name().value(), npc);
        }
        return byName;
    }
}
