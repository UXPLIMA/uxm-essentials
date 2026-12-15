package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.network.ServerPing;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ClusterPeers {

    private final ConcurrentHashMap<String, Long> lastSeenByOrigin = new ConcurrentHashMap<>();
    private final long livenessWindowMillis;

    public ClusterPeers(Duration livenessWindow) {
        Objects.requireNonNull(livenessWindow, "livenessWindow");
        if (livenessWindow.isNegative() || livenessWindow.isZero()) {
            throw new IllegalArgumentException("livenessWindow must be positive: " + livenessWindow);
        }
        this.livenessWindowMillis = livenessWindow.toMillis();
    }

    public void record(String origin, long epochMillis) {
        Objects.requireNonNull(origin, "origin");
        lastSeenByOrigin.merge(origin, epochMillis, Math::max);
    }

    public int livePeerCount(long now) {
        int live = 0;
        for (long lastSeen : lastSeenByOrigin.values()) {
            if (now - lastSeen <= livenessWindowMillis) {
                live++;
            }
        }
        return live;
    }

    public java.util.Set<String> liveServerIds(long now) {
        java.util.Set<String> live = new java.util.HashSet<>();
        lastSeenByOrigin.forEach((origin, lastSeen) -> {
            if (now - lastSeen <= livenessWindowMillis) {
                live.add(origin);
            }
        });
        return java.util.Set.copyOf(live);
    }

    public Optional<Long> lastActivity() {
        long latest = Long.MIN_VALUE;
        for (long lastSeen : lastSeenByOrigin.values()) {
            latest = Math.max(latest, lastSeen);
        }
        return latest == Long.MIN_VALUE ? Optional.empty() : Optional.of(latest);
    }

    public RemoteSyncListener listener() {
        return message -> {
            if (message instanceof ServerPing ping) {
                record(ping.originServer(), ping.epochMillis());
            }
        };
    }
}
