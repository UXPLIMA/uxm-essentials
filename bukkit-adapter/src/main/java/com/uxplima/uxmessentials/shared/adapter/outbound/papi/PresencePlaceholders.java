package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.time.Duration;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PresencePlaceholders {

    Optional<Snapshot> snapshot(PlayerRef who);

    record Snapshot(boolean afk, Duration afkFor, Optional<String> afkReason, boolean vanished, String nickname) {

        public Snapshot {
            java.util.Objects.requireNonNull(afkFor, "afkFor");
            java.util.Objects.requireNonNull(afkReason, "afkReason");
            java.util.Objects.requireNonNull(nickname, "nickname");
        }
    }
}
