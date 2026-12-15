package com.uxplima.uxmessentials.shared.application.hop;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.application.hop.port.PendingHop;
import com.uxplima.uxmessentials.shared.application.hop.port.PendingHopStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class HopWatchdog {

    private final PendingHopStore store;
    private final HopResolvers resolvers;
    private final HopCharges charges;
    private final Scheduler scheduler;
    private final Logger log;
    private final Duration requestTtl;
    private final AbandonedHops abandoned;
    private final Set<UUID> recording = ConcurrentHashMap.newKeySet();

    public HopWatchdog(
            PendingHopStore store,
            HopResolvers resolvers,
            HopCharges charges,
            Scheduler scheduler,
            Logger log,
            Duration requestTtl,
            Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.resolvers = Objects.requireNonNull(resolvers, "resolvers");
        this.charges = Objects.requireNonNull(charges, "charges");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.requestTtl = Objects.requireNonNull(requestTtl, "requestTtl");
        this.abandoned = new AbandonedHops(store, log, requestTtl, clock);
    }

    public boolean track(PlayerRef who, PendingHop pending, String label) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(pending, "pending");
        Objects.requireNonNull(label, "label");
        HopResolver resolver = resolvers
                .find(pending.kind())
                .orElseThrow(() -> new IllegalStateException("no hop resolver for " + pending.kind()));
        if (!recording.add(who.uuid())) {
            log.debug("event=cross_server_hop_refused player={} reason=concurrent_hop", who.uuid());
            turnAway(resolver, who, pending, label);
            return false;
        }
        try {
            if (!replaceEarlier(who)) {
                turnAway(resolver, who, pending, label);
                return false;
            }
            store.record(pending);
        } catch (RuntimeException unrecorded) {
            log.error("event=cross_server_hop_record_failed player=" + who.uuid(), unrecorded);
            clearQuietly(pending);
            unreachable(resolver, who, pending, label);
            return false;
        } finally {
            recording.remove(who.uuid());
        }
        try {
            scheduler.asyncAfter(requestTtl, () -> expire(resolver, who, pending, label));
            return true;
        } catch (RuntimeException unscheduled) {
            log.error("event=cross_server_hop_timer_failed player=" + who.uuid(), unscheduled);
            if (clearQuietly(pending) == 1) {
                unreachable(resolver, who, pending, label);
            }
            return false;
        }
    }

    private boolean replaceEarlier(PlayerRef who) {
        Optional<PendingHop> earlier = store.find(who.uuid());
        if (earlier.isEmpty()) {
            return true;
        }
        Optional<HopResolver> resolver = resolvers.find(earlier.get().kind());
        if (resolver.isEmpty()) {
            if (abandoned.claimUnresolvable(earlier.get())) {
                return true;
            }
            log.warn(
                    "event=cross_server_hop_replace_refused player={} earlier_kind={} reason=no_resolver",
                    who.uuid(),
                    earlier.get().kind());
            return false;
        }
        String earlierLabel = labelOf(resolver.get(), earlier.get());
        if (store.clear(earlier.get()) == 1) {
            charges.refund(resolver.get(), who, earlier.get().charge(), earlierLabel);
        }
        return true;
    }

    private void expire(HopResolver resolver, PlayerRef who, PendingHop pending, String label) {
        if (store.clear(pending) != 1) {
            return;
        }
        charges.fail(resolver, who, pending.charge(), HopNotice.TIMED_OUT, Map.of(), label);
    }

    private void turnAway(HopResolver resolver, PlayerRef who, PendingHop pending, String label) {
        charges.turnAway(resolver, who, pending.charge(), label);
        charges.report(resolver, who, HopNotice.BUSY, label);
    }

    private void unreachable(HopResolver resolver, PlayerRef who, PendingHop pending, String label) {
        charges.fail(
                resolver,
                who,
                pending.charge(),
                HopNotice.UNAVAILABLE,
                Map.of("server", pending.targetServer()),
                label);
    }

    private int clearQuietly(PendingHop pending) {
        try {
            return store.clear(pending);
        } catch (RuntimeException undeleted) {
            log.error("event=cross_server_hop_clear_failed player=" + pending.player(), undeleted);
            return -1;
        }
    }

    static String labelOf(HopResolver resolver, PendingHop hop) {
        try {
            return resolver.label(hop);
        } catch (RuntimeException unreadable) {
            return "#" + hop.target();
        }
    }
}
