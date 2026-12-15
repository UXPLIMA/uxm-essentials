package com.uxplima.uxmessentials.security.application.port;

import java.time.Instant;
import java.util.UUID;

public interface TrustStore {

    boolean isTrusted(UUID playerId, String ipHash, Instant now);

    void trust(UUID playerId, String ipHash, Instant until);

    void revoke(UUID playerId);
}
