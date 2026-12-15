package com.uxplima.uxmessentials.shared.application.hop;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.hop.port.HopConnector;
import com.uxplima.uxmessentials.shared.application.hop.port.HopGate;
import com.uxplima.uxmessentials.shared.application.hop.port.LocalWarmups;
import com.uxplima.uxmessentials.shared.application.hop.port.PendingHop;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class HopDepartures {

    private final HopGate gate;
    private final HopConnector connector;
    private final HopWatchdog watchdog;
    private final HopCharges charges;
    private final HopResolvers resolvers;
    private final Scheduler scheduler;
    private final String localServerId;
    private final Clock clock;
    private final LocalWarmups localWarmups;

    public HopDepartures(
            HopGate gate,
            HopConnector connector,
            HopWatchdog watchdog,
            HopCharges charges,
            HopResolvers resolvers,
            Scheduler scheduler,
            String localServerId,
            Clock clock) {
        this(gate, connector, watchdog, charges, resolvers, scheduler, localServerId, clock, LocalWarmups.NONE);
    }

    public HopDepartures(
            HopGate gate,
            HopConnector connector,
            HopWatchdog watchdog,
            HopCharges charges,
            HopResolvers resolvers,
            Scheduler scheduler,
            String localServerId,
            Clock clock,
            LocalWarmups localWarmups) {
        this.gate = Objects.requireNonNull(gate, "gate");
        this.connector = Objects.requireNonNull(connector, "connector");
        this.watchdog = Objects.requireNonNull(watchdog, "watchdog");
        this.charges = Objects.requireNonNull(charges, "charges");
        this.resolvers = Objects.requireNonNull(resolvers, "resolvers");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.localServerId = Objects.requireNonNull(localServerId, "localServerId");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.localWarmups = Objects.requireNonNull(localWarmups, "localWarmups");
    }

    public boolean admit(PlayerRef who, HopDeparture departure) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(departure, "departure");
        resolverFor(departure.kind());
        return gate.admits(who, departure);
    }

    public void send(
            PlayerRef who, HopDeparture departure, Optional<HopCharge> charge, Optional<HopSettlement> settlement) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(departure, "departure");
        Objects.requireNonNull(charge, "charge");
        Objects.requireNonNull(settlement, "settlement");
        HopResolver resolver = resolverFor(departure.kind());
        String target = departure.targetServer();
        if (!connector.isAvailable()) {
            charges.fail(resolver, who, charge, HopNotice.UNAVAILABLE, Map.of("server", target), departure.label());
            return;
        }
        PendingHop pending = new PendingHop(
                who.uuid(),
                departure.kind(),
                departure.target(),
                target,
                localServerId,
                clock.instant(),
                charge,
                settlement);
        if (!watchdog.track(who, pending, departure.label())) {
            return;
        }
        charges.tell(resolver, who, HopNotice.SENDING, Map.of("server", target), departure.label());
        scheduler.onEntity(who, () -> {
            try {
                localWarmups.supersede(who);
            } finally {
                connector.connect(who, target);
            }
        });
    }

    private HopResolver resolverFor(HopKind kind) {
        return resolvers.find(kind).orElseThrow(() -> new IllegalStateException("no hop resolver for " + kind));
    }
}
