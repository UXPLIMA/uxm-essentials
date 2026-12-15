package com.uxplima.uxmessentials.messaging.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface AfkStatus {

    AfkStatus NEVER = who -> Optional.empty();

    Optional<String> afkReasonOf(PlayerRef who);
}
