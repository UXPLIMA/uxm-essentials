package com.uxplima.uxmessentials.security.application.port;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public interface VerifiedSessions {

    Optional<Session> find(UUID player);

    void record(UUID player, String server, Optional<UUID> connection, Optional<String> ipHash, Instant now);

    boolean take(UUID player, String server, Session seen, Instant now);

    void release(UUID player, String server, Instant expiresAt);

    void releaseAll(String server, Instant startedAt);

    void revoke(UUID player);

    boolean proxySeen();

    void markProxySeen(Instant at);

    void forgetProxySeen();

    record Session(String heldBy, Optional<UUID> connection, Optional<String> ipHash, Optional<Instant> expiresAt) {

        public Session {
            Objects.requireNonNull(heldBy, "heldBy");
            Objects.requireNonNull(connection, "connection");
            Objects.requireNonNull(ipHash, "ipHash");
            Objects.requireNonNull(expiresAt, "expiresAt");
        }
    }
}
