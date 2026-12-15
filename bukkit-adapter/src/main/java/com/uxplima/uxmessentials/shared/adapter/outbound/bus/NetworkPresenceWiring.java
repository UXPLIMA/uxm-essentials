package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.networkpresence.NetworkRoster;
import com.uxplima.uxmessentials.shared.application.networkpresence.TrackNetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.PlayerNameIndex;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.NameCase;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NetworkPresenceWiring {

    private NetworkPresenceWiring() {}

    public static Wired wire(
            Bus bus,
            NetworkConfig network,
            PlayerNameIndex names,
            Supplier<NameCase> nameCase,
            Scheduler scheduler,
            Logger log) {
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(network, "network");
        Objects.requireNonNull(names, "names");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(log, "log");
        Clock clock = Clock.systemUTC();
        NetworkRoster roster =
                new NetworkRoster(network.serverId(), clock, network.peerLivenessWindow(), nameCase, names::shared);
        TrackNetworkPresence track =
                new TrackNetworkPresence(roster, NetworkPresenceSync.publisher(bus.publisher()), names, clock);
        bus.registry().register(NetworkPresenceSync.listener(track));
        Announcer announcer =
                network.enabled() ? new Announcer(track, scheduler, network.heartbeatInterval(), log) : null;
        return new Wired(roster, track, announcer, scheduler);
    }

    public static final class Wired {

        private final NetworkRoster presence;
        private final TrackNetworkPresence track;
        private final @org.jspecify.annotations.Nullable Announcer announcer;
        private final Scheduler scheduler;

        private Wired(
                NetworkRoster presence,
                TrackNetworkPresence track,
                @org.jspecify.annotations.Nullable Announcer announcer,
                Scheduler scheduler) {
            this.presence = presence;
            this.track = track;
            this.announcer = announcer;
            this.scheduler = scheduler;
        }

        public NetworkPresence presence() {
            return presence;
        }

        public TrackNetworkPresence track() {
            return track;
        }

        public void start() {
            Announcer loop = announcer;
            if (loop == null) {
                return;
            }
            scheduler.onGlobal(() -> scheduler.async(loop::start));
        }

        public void stop() {
            Announcer loop = announcer;
            if (loop != null) {
                loop.stop();
            }
        }
    }

    private static final class Announcer {

        private final TrackNetworkPresence track;
        private final Scheduler scheduler;
        private final Duration interval;
        private final Logger log;
        private volatile boolean running;
        private volatile boolean stopped;

        Announcer(TrackNetworkPresence track, Scheduler scheduler, Duration interval, Logger log) {
            this.track = track;
            this.scheduler = scheduler;
            this.interval = interval;
            this.log = log;
        }

        void start() {
            if (stopped || running) {
                return;
            }
            running = true;
            announce(true);
            scheduleNext();
        }

        void stop() {
            stopped = true;
            running = false;
        }

        private void scheduleNext() {
            if (running) {
                scheduler.asyncAfter(interval, this::tick);
            }
        }

        private void tick() {
            if (!running) {
                return;
            }
            announce(false);
            scheduleNext();
        }

        private void announce(boolean replyRequested) {
            try {
                track.announce(replyRequested);
            } catch (RuntimeException failure) {
                log.error("network presence announce failed", failure);
            }
        }
    }
}
