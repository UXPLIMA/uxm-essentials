package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.npc.application.port.NpcRepository;
import com.uxplima.uxmessentials.npc.application.port.NpcView;
import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.persistence.npc.CachedNpcRepository;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.network.NpcChanged;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NpcSync {

    private NpcSync() {}

    public static NpcRepository repository(CachedNpcRepository delegate, BusPublisher bus) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        return new Broadcasting(delegate, bus);
    }

    public static RemoteSyncListener listener(CachedNpcRepository cache, NpcView renderer, Scheduler scheduler) {
        Objects.requireNonNull(cache, "cache");
        Objects.requireNonNull(renderer, "renderer");
        Objects.requireNonNull(scheduler, "scheduler");
        return message -> {
            if (!(message instanceof NpcChanged changed)) {
                return;
            }
            NpcName name = NpcName.of(changed.name());
            scheduler.async(() -> reRender(cache, renderer, name));
        };
    }

    public static Runnable resync(CachedNpcRepository cache, NpcView renderer) {
        Objects.requireNonNull(cache, "cache");
        Objects.requireNonNull(renderer, "renderer");
        return () -> cache.reloadAll().ifPresent(swap -> {
            for (String key : swap.changedKeys()) {
                Npc fresh = swap.after().get(key);
                if (fresh != null) {
                    renderer.render(fresh);
                } else {
                    renderer.despawn(NpcName.of(key));
                }
            }
        });
    }

    private static void reRender(CachedNpcRepository cache, NpcView renderer, NpcName name) {
        Optional<Npc> fresh = cache.reload(name);
        if (fresh.isPresent()) {
            renderer.render(fresh.get());
        } else {
            renderer.despawn(name);
        }
    }

    private static final class Broadcasting implements NpcRepository {

        private final NpcRepository delegate;
        private final BusPublisher bus;

        Broadcasting(NpcRepository delegate, BusPublisher bus) {
            this.delegate = delegate;
            this.bus = bus;
        }

        @Override
        public Optional<Npc> find(NpcName name) {
            return delegate.find(name);
        }

        @Override
        public List<Npc> all() {
            return delegate.all();
        }

        @Override
        public boolean exists(NpcName name) {
            return delegate.exists(name);
        }

        @Override
        public void save(Npc npc) {
            delegate.save(npc);
            announce(npc.name());
        }

        @Override
        public void delete(NpcName name) {
            delegate.delete(name);
            announce(name);
        }

        private void announce(NpcName name) {
            bus.publish(new NpcChanged(bus.serverId(), name.value()));
        }
    }
}
