package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.ranks.application.CachedPlayerRankRepository;
import com.uxplima.uxmessentials.ranks.application.RankActions;
import com.uxplima.uxmessentials.ranks.application.port.PendingRankActions;
import com.uxplima.uxmessentials.ranks.application.port.PlayerRankRepository;
import com.uxplima.uxmessentials.ranks.domain.PlayerRank;
import com.uxplima.uxmessentials.ranks.domain.Prestige;
import com.uxplima.uxmessentials.ranks.domain.RankId;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.network.RankActionsKept;
import com.uxplima.uxmessentials.shared.network.RankChanged;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RankSync {

    private RankSync() {}

    public static PlayerRankRepository repository(CachedPlayerRankRepository delegate, BusPublisher bus, Logger log) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(log, "log");
        return new Broadcasting(delegate, bus, log);
    }

    public static PendingRankActions pendingActions(PendingRankActions delegate, BusPublisher bus, Logger log) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(log, "log");
        return new AnnouncingPending(delegate, bus, log);
    }

    public static RemoteSyncListener actionsListener(RankActions actions, PlayerLookup players) {
        Objects.requireNonNull(actions, "actions");
        Objects.requireNonNull(players, "players");
        return message -> {
            if (message instanceof RankActionsKept kept && players.isOnline(kept.player())) {
                players.findByUuid(kept.player()).ifPresent(actions::joined);
            }
        };
    }

    public static RemoteSyncListener listener(CachedPlayerRankRepository cache) {
        Objects.requireNonNull(cache, "cache");
        return message -> {
            if (message instanceof RankChanged changed) {
                cache.refresh(changed.player());
            }
        };
    }

    private static final class Broadcasting implements PlayerRankRepository {

        private final PlayerRankRepository delegate;
        private final BusPublisher bus;
        private final Logger log;

        Broadcasting(PlayerRankRepository delegate, BusPublisher bus, Logger log) {
            this.delegate = delegate;
            this.bus = bus;
            this.log = log;
        }

        @Override
        public Optional<PlayerRank> find(UUID playerId) {
            return delegate.find(playerId);
        }

        @Override
        public void save(UUID playerId, RankId rankId, Prestige prestige) {
            delegate.save(playerId, rankId, prestige);
            try {
                bus.publish(new RankChanged(bus.serverId(), playerId));
            } catch (RuntimeException failure) {
                log.error("failed to announce the rank change of player " + playerId, failure);
            }
        }

        @Override
        public Map<UUID, Integer> prestiged() {
            return delegate.prestiged();
        }
    }

    private static final class AnnouncingPending implements PendingRankActions {

        private final PendingRankActions delegate;
        private final BusPublisher bus;
        private final Logger log;

        AnnouncingPending(PendingRankActions delegate, BusPublisher bus, Logger log) {
            this.delegate = delegate;
            this.bus = bus;
            this.log = log;
        }

        @Override
        public void keep(UUID player, List<String> lines) {
            delegate.keep(player, lines);
            try {
                bus.publish(new RankActionsKept(bus.serverId(), player));
            } catch (RuntimeException failure) {
                log.error("failed to announce the kept rank actions of player " + player, failure);
            }
        }

        @Override
        public List<String> take(UUID player) {
            return delegate.take(player);
        }
    }
}
