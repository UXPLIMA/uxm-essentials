package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.moderation.application.port.JailCells;
import com.uxplima.uxmessentials.moderation.application.port.JailLocationStore;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.JailState;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.StoredJail;
import com.uxplima.uxmessentials.shared.application.hop.HopDeparture;
import com.uxplima.uxmessentials.shared.application.hop.HopDepartures;
import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class JailTransfer {

    static final Duration FIRST_RETRY = Duration.ofSeconds(30);

    static final Duration LONGEST_RETRY = Duration.ofMinutes(5);

    private final ModerationRepository repository;
    private final JailLocationStore store;
    private final Sanctions sanctions;
    private final JailCells cells;
    private final NetworkPresence network;
    private final Optional<HopDepartures> departures;
    private final JailHopAlerts alerts;
    private final Notifier notifier;
    private final Scheduler scheduler;
    private final Logger log;
    private final Clock clock;
    private final Map<UUID, Integer> attempts = new ConcurrentHashMap<>();
    private final Set<UUID> waiting = ConcurrentHashMap.newKeySet();

    public JailTransfer(
            ModerationRepository repository,
            JailLocationStore store,
            Sanctions sanctions,
            JailCells cells,
            NetworkPresence network,
            Optional<HopDepartures> departures,
            JailHopAlerts alerts,
            Notifier notifier,
            Scheduler scheduler,
            Logger log,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.store = Objects.requireNonNull(store, "store");
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
        this.cells = Objects.requireNonNull(cells, "cells");
        this.network = Objects.requireNonNull(network, "network");
        this.departures = Objects.requireNonNull(departures, "departures");
        this.alerts = Objects.requireNonNull(alerts, "alerts");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void send(PlayerRef target, String jail) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(jail, "jail");
        try {
            scheduler.async(() -> route(target.uuid(), Optional.of(jail), false));
        } catch (RuntimeException refused) {
            log.warn(
                    "event=jail_transfer_unscheduled player={} jail={} reason={}",
                    target.uuid(),
                    jail,
                    refused.toString());
        }
    }

    public void retryLater(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        UUID player = target.uuid();
        if (!waiting.add(player)) {
            return;
        }
        int attempt = attempts.merge(player, 1, Integer::sum);
        try {
            scheduler.asyncAfter(backoff(attempt), () -> {
                waiting.remove(player);
                route(player, Optional.empty(), true);
            });
        } catch (RuntimeException refused) {
            waiting.remove(player);
            log.warn("event=jail_transfer_retry_unscheduled player={} reason={}", player, refused.toString());
        }
    }

    static Duration backoff(int attempt) {
        int doublings = Math.min(Math.max(attempt - 1, 0), 10);
        Duration wait = FIRST_RETRY.multipliedBy(1L << doublings);
        return wait.compareTo(LONGEST_RETRY) > 0 ? LONGEST_RETRY : wait;
    }

    private void route(UUID player, Optional<String> expected, boolean retry) {
        try {
            routeOrThrow(player, expected, retry);
        } catch (RuntimeException failed) {
            log.error("event=jail_transfer_failed player=" + player, failed);
        }
    }

    private void routeOrThrow(UUID player, Optional<String> expected, boolean retry) {
        if (!retry) {
            forget(player);
        }
        Optional<PlayerRef> connected = connectedHere(player);
        if (connected.isEmpty()) {
            forget(player);
            return;
        }
        PlayerRef target = connected.get();
        if (!(repository.loadJail(target) instanceof JailState.Active sentence)
                || !sentence.isActiveAt(clock.instant())
                || expected.filter(name -> !name.equalsIgnoreCase(sentence.jail()))
                        .isPresent()) {
            forget(player);
            return;
        }
        Optional<StoredJail> stored = store.find(sentence.jail());
        if (stored.isEmpty()) {
            forget(player);
            sanctions.sendToJail(target, sentence.jail());
            return;
        }
        StoredJail cell = stored.get();
        if (departures.isEmpty() || !cell.livesElsewhere(network.localServer())) {
            forget(player);
            scheduler.onEntity(target, () -> cells.move(target, cell.location(), () -> {}, () -> {}));
            return;
        }
        String server = cell.knownServer().orElseThrow();
        if (network.isLive(server)) {
            if (sanctions.isFrozen(target)) {
                retryLater(target);
                return;
            }
            HopDeparture departure =
                    new HopDeparture(HopKind.JAIL, cell.name(), server, cell.name(), cell.location(), Optional.empty());
            departures.get().send(target, departure, Optional.empty(), Optional.empty());
            return;
        }
        scheduler.onEntity(target, () -> {
            if (cells.hasWorld(cell.location().world())) {
                forget(player);
                log.debug("event=jail_applied_here jail={} server={} reason=server_not_live", cell.name(), server);
                cells.move(target, cell.location(), () -> {}, () -> {});
                return;
            }
            if (!retry) {
                notifier.send(target, ModerationMessageKey.JAIL_HOP_FAILED, Map.of("jail", cell.name()));
            }
            alerts.failedHere(target, cell.name());
            retryLater(target);
        });
    }

    private Optional<PlayerRef> connectedHere(UUID player) {
        return network.find(player)
                .filter(online -> online.server().equals(network.localServer()))
                .map(OnlinePlayer::player);
    }

    private void forget(UUID player) {
        attempts.remove(player);
    }
}
