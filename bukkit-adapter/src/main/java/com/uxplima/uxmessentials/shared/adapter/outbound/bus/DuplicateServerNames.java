package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.network.ServerPing;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DuplicateServerNames {

    private final String serverName;
    private final long ownNonce;
    private final long windowMillis;
    private final LongSupplier clock;
    private final Logger log;
    private final ConcurrentHashMap<Long, Long> lastSeenByNonce = new ConcurrentHashMap<>();

    public DuplicateServerNames(String serverName, long ownNonce, Duration window, LongSupplier clock, Logger log) {
        this.serverName = Objects.requireNonNull(serverName, "serverName");
        Objects.requireNonNull(window, "window");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.log = Objects.requireNonNull(log, "log");
        if (ownNonce == ServerPing.NO_NONCE) {
            throw new IllegalArgumentException("a boot nonce must not be the no-nonce marker");
        }
        if (window.isNegative() || window.isZero()) {
            throw new IllegalArgumentException("window must be positive: " + window);
        }
        this.ownNonce = ownNonce;
        this.windowMillis = window.toMillis();
    }

    public String serverName() {
        return serverName;
    }

    public void inspect(ServerPing ping) {
        Objects.requireNonNull(ping, "ping");
        long nonce = ping.bootNonce();
        if (!serverName.equals(ping.originServer()) || nonce == ServerPing.NO_NONCE || nonce == ownNonce) {
            return;
        }
        long now = clock.getAsLong();
        prune(now);
        if (lastSeenByNonce.put(nonce, now) == null) {
            log.warn(
                    "Two backends share the network name '{}', so each drops the other's sync frames and nothing"
                            + " syncs between them. Set a unique network.server-name in config.conf on one of them"
                            + " and restart it.",
                    serverName);
        }
    }

    public boolean seen() {
        prune(clock.getAsLong());
        return !lastSeenByNonce.isEmpty();
    }

    private void prune(long now) {
        lastSeenByNonce.values().removeIf(lastSeen -> now - lastSeen > windowMillis);
    }
}
