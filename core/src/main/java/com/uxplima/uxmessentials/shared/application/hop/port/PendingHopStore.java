package com.uxplima.uxmessentials.shared.application.hop.port;

import java.util.Optional;
import java.util.UUID;

public interface PendingHopStore {

    void record(PendingHop pending);

    Optional<PendingHop> find(UUID player);

    int clear(PendingHop pending);
}
