package com.uxplima.uxmessentials.presence.application.port;

import java.util.List;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PresenceAudience {

    List<PlayerRef> online();
}
