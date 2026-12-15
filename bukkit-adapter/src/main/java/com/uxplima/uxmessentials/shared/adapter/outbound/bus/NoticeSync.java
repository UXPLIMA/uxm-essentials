package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PendingPlayerNotices;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerNotice;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.PlayerNoticesKept;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NoticeSync {

    private NoticeSync() {}

    public static PendingPlayerNotices pending(PendingPlayerNotices delegate, BusPublisher bus, Logger log) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(log, "log");
        return new Announcing(delegate, bus, log);
    }

    public static RemoteSyncListener listener(Consumer<PlayerRef> deliver, PlayerLookup players, Scheduler scheduler) {
        Objects.requireNonNull(deliver, "deliver");
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(scheduler, "scheduler");
        return message -> {
            if (message instanceof PlayerNoticesKept kept && players.isOnline(kept.recipient())) {
                players.findByUuid(kept.recipient())
                        .ifPresent(recipient -> scheduler.async(() -> deliver.accept(recipient)));
            }
        };
    }

    private static final class Announcing implements PendingPlayerNotices {

        private final PendingPlayerNotices delegate;
        private final BusPublisher bus;
        private final Logger log;

        Announcing(PendingPlayerNotices delegate, BusPublisher bus, Logger log) {
            this.delegate = delegate;
            this.bus = bus;
            this.log = log;
        }

        @Override
        public void keep(PlayerNotice notice) {
            delegate.keep(notice);
            try {
                bus.publish(new PlayerNoticesKept(bus.serverId(), notice.recipient()));
            } catch (RuntimeException failure) {
                log.error("failed to announce the kept notice of player " + notice.recipient(), failure);
            }
        }

        @Override
        public List<PlayerNotice> take(UUID recipient) {
            return delegate.take(recipient);
        }

        @Override
        public int purgeOlderThan(Instant cutoff) {
            return delegate.purgeOlderThan(cutoff);
        }
    }
}
