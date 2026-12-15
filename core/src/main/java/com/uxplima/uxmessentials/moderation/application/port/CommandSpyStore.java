package com.uxplima.uxmessentials.moderation.application.port;

import java.util.List;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface CommandSpyStore {

    boolean isSpying(PlayerRef who);

    boolean toggle(PlayerRef who);

    List<PlayerRef> activeSpies();
}
