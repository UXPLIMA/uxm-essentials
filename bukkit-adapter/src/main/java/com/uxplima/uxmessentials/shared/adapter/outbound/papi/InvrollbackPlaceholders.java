package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.time.Instant;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface InvrollbackPlaceholders {

    Optional<Instant> lastCapture(PlayerRef who);

    Optional<String> lastCause(PlayerRef who);
}
