package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.time.Duration;
import java.util.Optional;

import com.uxplima.uxmessentials.messaging.application.port.MuteAnswer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ModerationPlaceholders {

    MuteAnswer muted(PlayerRef who);

    boolean isJailed(PlayerRef who);

    boolean isFrozen(PlayerRef who);

    int warnCount(PlayerRef who);

    Optional<SanctionView> activeBan(PlayerRef who);

    Optional<SanctionView> activeMute(PlayerRef who);

    Optional<JailView> activeJail(PlayerRef who);

    record SanctionView(Optional<Duration> remaining, String reason, String issuer) {}

    record JailView(String jail, Optional<Duration> remaining, boolean onlineOnly, String reason, String issuer) {}
}
