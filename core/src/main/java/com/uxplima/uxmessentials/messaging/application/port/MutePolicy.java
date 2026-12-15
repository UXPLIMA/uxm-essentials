package com.uxplima.uxmessentials.messaging.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface MutePolicy {

    MutePolicy NEVER = who -> MuteAnswer.NOT_MUTED;

    MuteAnswer check(PlayerRef who);
}
