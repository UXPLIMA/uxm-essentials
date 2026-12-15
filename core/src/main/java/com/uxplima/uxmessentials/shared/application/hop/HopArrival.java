package com.uxplima.uxmessentials.shared.application.hop;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import com.uxplima.uxmessentials.shared.application.hop.port.PendingHop;
import com.uxplima.uxmessentials.shared.application.hop.port.PendingHopStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class HopArrival {

    private final PendingHopStore store;
    private final HopResolvers resolvers;
    private final HopCharges charges;
    private final Scheduler scheduler;
    private final Logger log;
    private final String localServerId;
    private final Duration arrivalDelay;
    private final AbandonedHops abandoned;
    private final Set<Claimed> claimed = ConcurrentHashMap.newKeySet();
    private volatile boolean stopped;
    private final AtomicInteger inFlight = new AtomicInteger();

    private final Object drained = new Object();

    public HopArrival(
            PendingHopStore store,
            HopResolvers resolvers,
            HopCharges charges,
            Scheduler scheduler,
            Logger log,
            String localServerId,
            Duration arrivalDelay,
            Duration requestTtl,
            Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.resolvers = Objects.requireNonNull(resolvers, "resolvers");
        this.charges = Objects.requireNonNull(charges, "charges");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.localServerId = Objects.requireNonNull(localServerId, "localServerId");
        this.arrivalDelay = Objects.requireNonNull(arrivalDelay, "arrivalDelay");
        this.abandoned = new AbandonedHops(store, log, requestTtl, clock);
    }

    public void onArrival(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        scheduler.async(() -> triage(who));
    }

    private void triage(PlayerRef who) {
        if (!admit()) {
            return;
        }
        try {
            triageAdmitted(who);
        } finally {
            leave();
        }
    }

    private void triageAdmitted(PlayerRef who) {
        Optional<PendingHop> found = store.find(who.uuid());
        if (found.isEmpty()) {
            return;
        }
        PendingHop pending = found.get();
        Optional<HopResolver> known = resolvers.find(pending.kind());
        if (known.isEmpty()) {
            if (!abandoned.claimUnresolvable(pending)) {
                log.warn(
                        "event=cross_server_hop_unknown_kind player={} kind={} outcome=left_for_origin",
                        who.uuid(),
                        pending.kind());
            }
            return;
        }
        HopResolver resolver = known.get();
        boolean expired = abandoned.expired(pending);
        boolean misrouted = !pending.targetServer().equals(localServerId);
        if (!expired && !misrouted) {
            scheduler.asyncAfter(arrivalDelay, () -> complete(who, pending, resolver));
            return;
        }
        String label = HopWatchdog.labelOf(resolver, pending);
        if (store.clear(pending) != 1) {
            return;
        }
        HopNotice reason = expired ? HopNotice.TIMED_OUT : HopNotice.MISROUTED;
        charges.fail(resolver, who, pending.charge(), reason, Map.of(), label);
    }

    private void complete(PlayerRef who, PendingHop pending, HopResolver resolver) {
        if (!admit()) {
            return;
        }
        try {
            completeAdmitted(who, pending, resolver);
        } finally {
            leave();
        }
    }

    private void completeAdmitted(PlayerRef who, PendingHop pending, HopResolver resolver) {
        HopResolution resolution = resolver.resolve(pending);
        if (store.clear(pending) != 1) {
            return;
        }
        Optional<HopLanding> landing = resolution.landing();
        String label = resolution.label();
        if (resolution.withdrawn()) {
            charges.refund(resolver, who, pending.charge(), label);
            return;
        }
        if (landing.isEmpty()) {
            charges.fail(resolver, who, pending.charge(), HopNotice.FAILED, Map.of(), label);
            return;
        }
        Claimed hop = new Claimed(who, pending, resolver, label);
        claimed.add(hop);
        if (stopped) {
            hop.refundAtStop();
            return;
        }
        try {
            scheduler.onEntity(who, () -> move(hop, landing.get()), () -> {
                if (hop.end()) {
                    offTick(hop::refundCharge);
                }
            });
        } catch (RuntimeException scheduleFailure) {
            log.error("event=cross_server_hop_move_unscheduled player=" + who.uuid(), scheduleFailure);
            hop.fail();
        }
    }

    public void stop(Duration drainTimeout) {
        Objects.requireNonNull(drainTimeout, "drainTimeout");
        stopped = true;
        awaitInFlight(drainTimeout);
        for (Claimed hop : Set.copyOf(claimed)) {
            hop.refundAtStop();
        }
    }

    private boolean admit() {
        inFlight.incrementAndGet();
        if (stopped) {
            leave();
            return false;
        }
        return true;
    }

    private void leave() {
        if (inFlight.decrementAndGet() == 0) {
            synchronized (drained) {
                drained.notifyAll();
            }
        }
    }

    private void awaitInFlight(Duration timeout) {
        long deadline = System.nanoTime() + timeout.toNanos();
        synchronized (drained) {
            while (inFlight.get() > 0) {
                long left = deadline - System.nanoTime();
                if (left <= 0) {
                    log.warn("event=cross_server_hop_drain_incomplete pending={}", inFlight.get());
                    return;
                }
                try {
                    TimeUnit.NANOSECONDS.timedWait(drained, left);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    private void move(Claimed hop, HopLanding landing) {
        hop.moving = true;
        if (hop.ended.get()) {
            return;
        }
        Runnable landed = () -> {
            if (hop.end()) {
                if (hop.pending.settlement().isPresent()) {
                    offTick(() -> charges.settle(hop.resolver, hop.who, hop.pending, hop.label));
                }
                charges.tell(hop.resolver, hop.who, HopNotice.ARRIVED, Map.of(), hop.label);
            }
        };
        Runnable missed = () -> {
            if (hop.end()) {
                offTick(hop::failCharge);
            }
        };
        try {
            landing.land(hop.who, landed, missed);
        } catch (RuntimeException moveFailure) {
            log.error("event=cross_server_hop_move_failed player=" + hop.who.uuid(), moveFailure);
            missed.run();
        }
    }

    private final class Claimed {

        private final PlayerRef who;
        private final PendingHop pending;
        private final HopResolver resolver;
        private final String label;
        private final AtomicBoolean ended = new AtomicBoolean();
        private volatile boolean moving;

        Claimed(PlayerRef who, PendingHop pending, HopResolver resolver, String label) {
            this.who = who;
            this.pending = pending;
            this.resolver = resolver;
            this.label = label;
        }

        boolean end() {
            if (!ended.compareAndSet(false, true)) {
                return false;
            }
            claimed.remove(this);
            return true;
        }

        void refundAtStop() {
            if (!end()) {
                return;
            }
            if (moving) {
                log.warn(
                        "event=cross_server_hop_stop_refund player={} target={} outcome=refunded_after_move_started",
                        who.uuid(),
                        label);
            } else {
                log.info(
                        "event=cross_server_hop_stop_refund player={} target={} outcome=refunded_unmoved",
                        who.uuid(),
                        label);
            }
            refundCharge();
        }

        void fail() {
            if (end()) {
                failCharge();
            }
        }

        void refundCharge() {
            charges.refund(resolver, who, pending.charge(), label);
        }

        void failCharge() {
            charges.fail(resolver, who, pending.charge(), HopNotice.FAILED, Map.of(), label);
        }
    }

    private void offTick(Runnable work) {
        inFlight.incrementAndGet();
        Runnable counted = () -> {
            try {
                work.run();
            } finally {
                leave();
            }
        };
        boolean handed = false;
        try {
            scheduler.async(counted);
            handed = true;
        } catch (RuntimeException rejected) {
            log.warn("event=cross_server_hop_async_rejected reason={}", rejected.toString());
            handed = true;
            counted.run();
        } finally {
            if (!handed) {
                leave();
            }
        }
    }
}
