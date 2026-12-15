package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.holograms.adapter.outbound.EventDrivenNpcLocator;
import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.holograms.application.port.HologramView;
import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.persistence.holograms.CachedHologramRepository;
import com.uxplima.uxmessentials.persistence.npc.CachedNpcRepository;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.network.HologramChanged;
import com.uxplima.uxmessentials.shared.network.NpcChanged;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HologramSync {

    private HologramSync() {}

    public static HologramRepository repository(CachedHologramRepository delegate, BusPublisher bus) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        return new Broadcasting(delegate, bus);
    }

    public static RemoteSyncListener listener(
            CachedHologramRepository cache, HologramView renderer, Scheduler scheduler) {
        Objects.requireNonNull(cache, "cache");
        Objects.requireNonNull(renderer, "renderer");
        Objects.requireNonNull(scheduler, "scheduler");
        return message -> {
            if (!(message instanceof HologramChanged changed)) {
                return;
            }
            HologramName name = HologramName.of(changed.name());
            scheduler.async(() -> reRender(cache, renderer, name));
        };
    }

    public static Runnable resync(CachedHologramRepository cache, HologramView renderer) {
        Objects.requireNonNull(cache, "cache");
        Objects.requireNonNull(renderer, "renderer");
        return () -> {
            Set<String> redrawn = new HashSet<>();
            cache.reloadAll().ifPresent(swap -> {
                for (String key : swap.changedKeys()) {
                    redrawn.add(key);
                    Hologram fresh = swap.after().get(key);
                    if (fresh != null) {
                        renderer.render(fresh);
                    } else {
                        renderer.despawn(HologramName.of(key));
                    }
                }
            });
            for (String name : cache.refreshViewerLists()) {
                if (!redrawn.contains(name)) {
                    cache.find(HologramName.of(name)).ifPresent(renderer::render);
                }
            }
        };
    }

    public static RemoteSyncListener npcListener(
            CachedNpcRepository npcs, EventDrivenNpcLocator locator, Scheduler scheduler) {
        Objects.requireNonNull(npcs, "npcs");
        Objects.requireNonNull(locator, "locator");
        Objects.requireNonNull(scheduler, "scheduler");
        return message -> {
            if (!(message instanceof NpcChanged changed)) {
                return;
            }
            NpcName name = NpcName.of(changed.name());
            scheduler.async(() -> locator.refresh(name.value(), npcs.reload(name)));
        };
    }

    public static Runnable npcResync(CachedNpcRepository npcs, EventDrivenNpcLocator locator) {
        Objects.requireNonNull(npcs, "npcs");
        Objects.requireNonNull(locator, "locator");
        return () -> npcs.reloadAll().ifPresent(swap -> {
            for (String key : swap.changedKeys()) {
                locator.refresh(key, Optional.ofNullable(swap.after().get(key)));
            }
        });
    }

    private static void reRender(CachedHologramRepository cache, HologramView renderer, HologramName name) {
        Optional<Hologram> fresh = cache.reload(name);
        if (fresh.isPresent()) {
            renderer.render(fresh.get());
        } else {
            renderer.despawn(name);
        }
    }

    private static final class Broadcasting implements HologramRepository {

        private final HologramRepository delegate;
        private final BusPublisher bus;

        Broadcasting(HologramRepository delegate, BusPublisher bus) {
            this.delegate = delegate;
            this.bus = bus;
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
            announce(hologram.name());
        }

        @Override
        public void delete(HologramName name) {
            delegate.delete(name);
            announce(name);
        }

        @Override
        public Set<UUID> manualViewers(HologramName name) {
            return delegate.manualViewers(name);
        }

        @Override
        public void showTo(HologramName name, UUID viewer) {
            delegate.showTo(name, viewer);
            announce(name);
        }

        @Override
        public void hideFrom(HologramName name, UUID viewer) {
            delegate.hideFrom(name, viewer);
            announce(name);
        }

        @Override
        public Set<UUID> blacklisted(HologramName name) {
            return delegate.blacklisted(name);
        }

        @Override
        public void addToBlacklist(HologramName name, UUID viewer) {
            delegate.addToBlacklist(name, viewer);
            announce(name);
        }

        @Override
        public void removeFromBlacklist(HologramName name, UUID viewer) {
            delegate.removeFromBlacklist(name, viewer);
            announce(name);
        }

        private void announce(HologramName name) {
            bus.publish(new HologramChanged(bus.serverId(), name.value()));
        }
    }
}
