package com.uxplima.uxmessentials.shared.adapter.outbound.hop;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

import org.bukkit.event.Listener;

import com.uxplima.uxmessentials.shared.adapter.inbound.hop.HopArrivalListener;
import com.uxplima.uxmessentials.shared.application.hop.HopArrival;
import com.uxplima.uxmessentials.shared.application.hop.HopCharges;
import com.uxplima.uxmessentials.shared.application.hop.HopDepartures;
import com.uxplima.uxmessentials.shared.application.hop.HopResolver;
import com.uxplima.uxmessentials.shared.application.hop.HopResolvers;
import com.uxplima.uxmessentials.shared.application.hop.HopWatchdog;
import com.uxplima.uxmessentials.shared.application.hop.port.HopConnector;
import com.uxplima.uxmessentials.shared.application.hop.port.HopGate;
import com.uxplima.uxmessentials.shared.application.hop.port.LocalWarmups;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;

public final class CrossServerHops {

    private static final Duration STOP_DRAIN = Duration.ofSeconds(10);

    private final HopResolvers resolvers;
    private final HopCharges charges;
    private final HopWatchdog watchdog;
    private final HopArrival arrival;
    private final HopConnector connector;
    private final Scheduler scheduler;
    private final String server;
    private final Clock clock;
    private volatile LocalWarmups localWarmups = LocalWarmups.NONE;

    public CrossServerHops(
            HopResolvers resolvers,
            HopCharges charges,
            HopWatchdog watchdog,
            HopArrival arrival,
            HopConnector connector,
            Scheduler scheduler,
            String server,
            Clock clock) {
        this.resolvers = Objects.requireNonNull(resolvers, "resolvers");
        this.charges = Objects.requireNonNull(charges, "charges");
        this.watchdog = Objects.requireNonNull(watchdog, "watchdog");
        this.arrival = Objects.requireNonNull(arrival, "arrival");
        this.connector = Objects.requireNonNull(connector, "connector");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.server = Objects.requireNonNull(server, "server");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void register(HopResolver resolver) {
        resolvers.register(resolver);
    }

    public HopCharges charges() {
        return charges;
    }

    public String server() {
        return server;
    }

    public HopDepartures departures(HopGate gate) {
        Objects.requireNonNull(gate, "gate");
        return new HopDepartures(
                gate,
                connector,
                watchdog,
                charges,
                resolvers,
                scheduler,
                server,
                clock,
                who -> localWarmups.supersede(who));
    }

    public void bindLocalWarmups(LocalWarmups warmups) {
        localWarmups = Objects.requireNonNull(warmups, "warmups");
    }

    public void stopArrivals() {
        arrival.stop(STOP_DRAIN);
    }

    public Listener arrivalListener() {
        return new HopArrivalListener(arrival, resolvers);
    }
}
