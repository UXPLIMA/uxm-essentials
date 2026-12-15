package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.persistence.skin.CachedSkinRepository;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.network.PlayerSkinChanged;
import com.uxplima.uxmessentials.skin.application.DressLogin;
import com.uxplima.uxmessentials.skin.application.port.SkinRepository;
import com.uxplima.uxmessentials.skin.application.port.SkinView;
import com.uxplima.uxmessentials.skin.domain.PlayerSkin;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SkinSync {

    private SkinSync() {}

    public static SkinRepository repository(CachedSkinRepository delegate, BusPublisher bus, Logger log) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(log, "log");
        return new Broadcasting(delegate, bus, log);
    }

    public static RemoteSyncListener listener(
            CachedSkinRepository cache,
            DressLogin dressLogin,
            SkinView view,
            PlayerLookup players,
            Scheduler scheduler,
            BooleanSupplier active) {
        Objects.requireNonNull(cache, "cache");
        Objects.requireNonNull(dressLogin, "dressLogin");
        Objects.requireNonNull(view, "view");
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(active, "active");
        return message -> {
            if (!(message instanceof PlayerSkinChanged changed)) {
                return;
            }
            UUID player = changed.player();
            cache.invalidate(player);
            if (!active.getAsBoolean() || !players.isOnline(player)) {
                return;
            }
            scheduler.async(() -> players.findByUuid(player)
                    .ifPresent(who -> dressLogin
                            .resolve(who.uuid(), who.name())
                            .ifPresent(dressed -> view.apply(who, dressed.texture(), dressed.model()))));
        };
    }

    private static final class Broadcasting implements SkinRepository {

        private final SkinRepository delegate;
        private final BusPublisher bus;
        private final Logger log;

        Broadcasting(SkinRepository delegate, BusPublisher bus, Logger log) {
            this.delegate = delegate;
            this.bus = bus;
            this.log = log;
        }

        @Override
        public Optional<PlayerSkin> find(UUID player) {
            return delegate.find(player);
        }

        @Override
        public void save(PlayerSkin skin) {
            delegate.save(skin);
            announce(skin.owner().uuid());
        }

        @Override
        public void delete(UUID player) {
            delegate.delete(player);
            announce(player);
        }

        private void announce(UUID player) {
            try {
                bus.publish(new PlayerSkinChanged(bus.serverId(), player));
            } catch (RuntimeException failure) {
                log.error("failed to announce the skin change of player " + player, failure);
            }
        }
    }
}
