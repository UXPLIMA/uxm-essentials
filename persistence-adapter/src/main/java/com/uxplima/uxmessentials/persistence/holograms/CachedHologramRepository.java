package com.uxplima.uxmessentials.persistence.holograms;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;

import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.persistence.runtime.ReadThroughCache;
import com.uxplima.uxmessentials.persistence.runtime.SnapshotSwap;

public final class CachedHologramRepository implements HologramRepository {

    private static final long MAX_VIEWER_SETS = 512L;
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(10);

    private final HologramRepository delegate;
    private final AtomicReference<Map<String, Hologram>> loaded = new AtomicReference<>();

    private final ReadThroughCache<String, Set<UUID>> viewers;
    private final ReadThroughCache<String, Set<UUID>> blacklists;

    public CachedHologramRepository(HologramRepository delegate) {
        this(delegate, DEFAULT_TTL);
    }

    public CachedHologramRepository(HologramRepository delegate, Duration ttl) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(ttl, "ttl");
        this.viewers =
                ReadThroughCache.create(name -> delegate.manualViewers(HologramName.of(name)), MAX_VIEWER_SETS, ttl);
        this.blacklists =
                ReadThroughCache.create(name -> delegate.blacklisted(HologramName.of(name)), MAX_VIEWER_SETS, ttl);
    }

    @Override
    public Optional<Hologram> find(HologramName name) {
        Objects.requireNonNull(name, "name");
        return Optional.ofNullable(index().get(name.value()));
    }

    @Override
    public List<Hologram> all() {
        return List.copyOf(index().values());
    }

    @Override
    public boolean exists(HologramName name) {
        Objects.requireNonNull(name, "name");
        return index().containsKey(name.value());
    }

    @Override
    public void save(Hologram hologram) {
        Objects.requireNonNull(hologram, "hologram");
        delegate.save(hologram);
        republish(next -> next.put(hologram.name().value(), hologram));
    }

    @Override
    public void delete(HologramName name) {
        Objects.requireNonNull(name, "name");
        delegate.delete(name);
        republish(next -> next.remove(name.value()));
        viewers.invalidate(name.value());
        blacklists.invalidate(name.value());
    }

    @Override
    public Set<UUID> manualViewers(HologramName name) {
        Objects.requireNonNull(name, "name");
        return viewers.get(name.value());
    }

    @Override
    public void showTo(HologramName name, UUID viewer) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(viewer, "viewer");
        delegate.showTo(name, viewer);
        viewers.invalidate(name.value());
    }

    @Override
    public void hideFrom(HologramName name, UUID viewer) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(viewer, "viewer");
        delegate.hideFrom(name, viewer);
        viewers.invalidate(name.value());
    }

    @Override
    public Set<UUID> blacklisted(HologramName name) {
        Objects.requireNonNull(name, "name");
        return blacklists.get(name.value());
    }

    @Override
    public void addToBlacklist(HologramName name, UUID viewer) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(viewer, "viewer");
        delegate.addToBlacklist(name, viewer);
        blacklists.invalidate(name.value());
    }

    @Override
    public void removeFromBlacklist(HologramName name, UUID viewer) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(viewer, "viewer");
        delegate.removeFromBlacklist(name, viewer);
        blacklists.invalidate(name.value());
    }

    public Optional<SnapshotSwap<Hologram>> reloadAll() {
        Optional<SnapshotSwap<Hologram>> swap = SnapshotSwap.reload(loaded, this::loadAll);
        swap.ifPresent(done -> done.changedKeys().forEach(name -> {
            viewers.invalidate(name);
            blacklists.invalidate(name);
        }));
        return swap;
    }

    public Set<String> refreshViewerLists() {
        Map<String, Hologram> current = loaded.get();
        if (current == null) {
            return Set.of();
        }
        Set<String> changed = new TreeSet<>();
        for (String name : current.keySet()) {
            boolean viewersChanged = refresh(viewers, name, delegate::manualViewers);
            boolean blacklistChanged = refresh(blacklists, name, delegate::blacklisted);
            if (viewersChanged || blacklistChanged) {
                changed.add(name);
            }
        }
        return changed;
    }

    private static boolean refresh(
            ReadThroughCache<String, Set<UUID>> cache, String name, Function<HologramName, Set<UUID>> load) {
        Optional<Set<UUID>> cached = cache.getIfPresent(name);
        if (cached.isEmpty()) {
            return false;
        }
        Set<UUID> fresh = load.apply(HologramName.of(name));
        return !fresh.equals(cached.get()) && cache.replace(name, cached.get(), fresh);
    }

    public void invalidateAll() {
        loaded.set(null);
        viewers.invalidateAll();
        blacklists.invalidateAll();
    }

    public Optional<Hologram> reload(HologramName name) {
        Objects.requireNonNull(name, "name");
        Optional<Hologram> fresh = delegate.find(name);
        if (fresh.isPresent()) {
            Hologram hologram = fresh.get();
            republish(next -> next.put(name.value(), hologram));
        } else {
            republish(next -> next.remove(name.value()));
        }
        viewers.invalidate(name.value());
        blacklists.invalidate(name.value());
        return fresh;
    }

    private Map<String, Hologram> index() {
        Map<String, Hologram> current = loaded.get();
        if (current != null) {
            return current;
        }
        Map<String, Hologram> fresh = loadAll();
        if (loaded.compareAndSet(null, fresh)) {
            return fresh;
        }
        Map<String, Hologram> winner = loaded.get();
        return winner != null ? winner : fresh;
    }

    private void republish(Consumer<Map<String, Hologram>> edit) {
        while (true) {
            Map<String, Hologram> current = index();
            Map<String, Hologram> next = new LinkedHashMap<>(current);
            edit.accept(next);
            if (loaded.compareAndSet(current, next)) {
                return;
            }
        }
    }

    private Map<String, Hologram> loadAll() {
        Map<String, Hologram> byName = new LinkedHashMap<>();
        for (Hologram hologram : delegate.all()) {
            byName.put(hologram.name().value(), hologram);
        }
        return byName;
    }
}
