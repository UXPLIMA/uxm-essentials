package com.uxplima.uxmessentials.moderation.application.port;

import java.time.Instant;
import java.util.UUID;

public interface ExemptionSightings {

    void record(UUID player, String server, boolean held, Instant at);

    Sighting sighting(UUID player);

    enum Sighting {
        HELD,
        NOT_HELD,
        NEVER_SEEN
    }
}
