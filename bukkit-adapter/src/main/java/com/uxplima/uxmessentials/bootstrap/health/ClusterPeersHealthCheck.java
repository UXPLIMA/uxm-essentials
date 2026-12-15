package com.uxplima.uxmessentials.bootstrap.health;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.function.LongSupplier;

import com.uxplima.uxmessentials.shared.adapter.outbound.bus.ClusterPeers;
import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ClusterPeersHealthCheck implements HealthCheck {

    private final ClusterPeers peers;
    private final LongSupplier clock;

    public ClusterPeersHealthCheck(ClusterPeers peers) {
        this(peers, System::currentTimeMillis);
    }

    ClusterPeersHealthCheck(ClusterPeers peers, LongSupplier clock) {
        this.peers = Objects.requireNonNull(peers, "peers");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public String name() {
        return "cluster-peers";
    }

    @Override
    public HealthResult check() {
        long now = clock.getAsLong();
        int count = peers.livePeerCount(now);
        if (count == 0) {
            return HealthResult.ok("standalone (no peers seen)");
        }
        return HealthResult.ok(count + " peer(s) seen, last activity " + lastActivity(now));
    }

    private String lastActivity(long now) {
        Optional<Long> last = peers.lastActivity();
        if (last.isEmpty()) {
            return "never";
        }
        long agoMillis = Math.max(0, now - last.get());
        return Duration.ofMillis(agoMillis).toSeconds() + "s ago";
    }
}
