package com.uxplima.uxmessentials.persistence.worlds;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.persistence.runtime.SnapshotSwap;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import com.uxplima.uxmessentials.worlds.domain.NetworkWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldName;

public final class CachedWorldRepository implements WorldRepository {

    private final WorldRepository delegate;
    private final String server;
    private final AtomicReference<Map<String, NetworkWorld>> loaded = new AtomicReference<>();

    public CachedWorldRepository(WorldRepository delegate, String server) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public Optional<ManagedWorld> find(WorldName name) {
        return Optional.ofNullable(index().get(key(server, name.value()))).map(NetworkWorld::world);
    }

    @Override
    public List<ManagedWorld> all() {
        return index().values().stream()
                .filter(world -> world.livesOn(server))
                .map(NetworkWorld::world)
                .toList();
    }

    @Override
    public boolean exists(WorldName name) {
        return index().containsKey(key(server, name.value()));
    }

    @Override
    public void save(ManagedWorld world) {
        delegate.save(world);
        republish(next -> next.put(key(server, world.name().value()), new NetworkWorld(server, world)));
    }

    @Override
    public void delete(WorldName name) {
        delegate.delete(name);
        republish(next -> next.remove(key(server, name.value())));
    }

    @Override
    public List<NetworkWorld> network() {
        return List.copyOf(index().values());
    }

    public Optional<SnapshotSwap<NetworkWorld>> reloadAll() {
        return SnapshotSwap.reload(loaded, this::loadAll);
    }

    public void invalidateAll() {
        loaded.set(null);
    }

    private Map<String, NetworkWorld> index() {
        Map<String, NetworkWorld> current = loaded.get();
        if (current != null) {
            return current;
        }
        Map<String, NetworkWorld> fresh = loadAll();
        if (loaded.compareAndSet(null, fresh)) {
            return fresh;
        }
        Map<String, NetworkWorld> winner = loaded.get();
        return winner != null ? winner : fresh;
    }

    private void republish(Consumer<Map<String, NetworkWorld>> edit) {
        while (true) {
            Map<String, NetworkWorld> current = index();
            Map<String, NetworkWorld> next = new LinkedHashMap<>(current);
            edit.accept(next);
            if (loaded.compareAndSet(current, next)) {
                return;
            }
        }
    }

    private Map<String, NetworkWorld> loadAll() {
        Map<String, NetworkWorld> map = new LinkedHashMap<>();
        for (NetworkWorld world : delegate.network()) {
            map.put(key(world.server(), world.name().value()), world);
        }
        return map;
    }

    private static String key(String server, String name) {
        return server + '\u0000' + name;
    }
}
