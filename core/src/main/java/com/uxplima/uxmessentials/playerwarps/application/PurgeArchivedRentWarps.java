package com.uxplima.uxmessentials.playerwarps.application;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpEconomy;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.RentArchiveCursor;
import com.uxplima.uxmessentials.playerwarps.domain.ChargeError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.RentState;
import com.uxplima.uxmessentials.playerwarps.domain.WarpStatus;
import com.uxplima.uxmessentials.playerwarps.domain.event.PlayerWarpDeleted;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PurgeArchivedRentWarps {

    private final PlayerWarpRepository repository;
    private final PlayerWarpEconomy economy;
    private final DomainEventPublisher events;
    private final RentConfig config;
    private final Clock clock;
    private final Logger log;
    private volatile Optional<RentArchiveCursor> cursor = Optional.empty();

    public PurgeArchivedRentWarps(
            PlayerWarpRepository repository,
            PlayerWarpEconomy economy,
            DomainEventPublisher events,
            RentConfig config,
            Clock clock,
            Logger log) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.events = Objects.requireNonNull(events, "events");
        this.config = Objects.requireNonNull(config, "config");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.log = Objects.requireNonNull(log, "log");
    }

    public int purgeDue(int limit) {
        List<PlayerWarp> due;
        try {
            due = due(limit);
        } catch (RuntimeException failure) {
            log.error("event=playerwarp_rent_hard_delete_query_failed", failure);
            return 0;
        }
        List<String> deleted = new ArrayList<>();
        for (PlayerWarp warp : due) {
            try {
                if (purge(warp)) {
                    deleted.add(token(warp) + ":" + warp.name().value());
                }
            } catch (RuntimeException failure) {
                log.error("event=playerwarp_rent_hard_delete_failed warp=" + token(warp), failure);
            }
        }
        if (!deleted.isEmpty()) {
            log.info(
                    "event=playerwarp_rent_hard_deleted count={} after_days={} warps={}",
                    deleted.size(),
                    config.hardDeleteAfter().toDays(),
                    String.join(",", deleted));
        }
        return deleted.size();
    }

    public List<PlayerWarp> due(int limit) {
        if (!config.hardDeletes()) {
            return List.of();
        }
        List<PlayerWarp> page = repository.archivedForRent(cutoff(), cursor, limit);
        cursor = page.size() < limit ? Optional.empty() : cursorAfter(page.getLast());
        return page;
    }

    public boolean purge(PlayerWarp warp) {
        Objects.requireNonNull(warp, "warp");
        Instant cutoff = cutoff();
        if (!config.hardDeletes() || config.isExempt(warp) || !qualifies(warp, cutoff)) {
            return false;
        }
        Optional<PlayerWarpId> id = warp.id();
        if (id.isEmpty()) {
            return false;
        }
        Optional<PlayerWarp> stored = repository.findById(id.get());
        if (stored.isEmpty()) {
            return false;
        }
        PlayerWarp fresh = stored.get();
        if (config.isExempt(fresh) || !qualifies(fresh, cutoff) || !economy.canPayOutOffline(id.get())) {
            return false;
        }
        Result<Unit, ChargeError> paid = economy.withdraw(id.get(), fresh.owner());
        if (paid.isErr()) {
            return false;
        }
        if (!repository.deleteIfArchivedForRent(id.get(), cutoff)) {
            return false;
        }
        events.publish(new PlayerWarpDeleted(fresh.owner(), fresh.name()));
        return true;
    }

    private static Optional<RentArchiveCursor> cursorAfter(PlayerWarp last) {
        Optional<Instant> deadline = last.rent().flatMap(RentState::archiveAfter);
        if (deadline.isEmpty() || last.id().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new RentArchiveCursor(deadline.get(), last.id().get()));
    }

    private static String token(PlayerWarp warp) {
        return warp.id().map(id -> Long.toString(id.value())).orElse("?");
    }

    private Instant cutoff() {
        return clock.instant().minus(config.hardDeleteAfter());
    }

    private static boolean qualifies(PlayerWarp warp, Instant cutoff) {
        if (warp.status() != WarpStatus.ARCHIVED || warp.updatedAt().isAfter(cutoff)) {
            return false;
        }
        return warp.rent()
                .flatMap(RentState::archiveAfter)
                .map(deadline -> !deadline.isAfter(cutoff))
                .orElse(false);
    }
}
