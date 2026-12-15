package com.uxplima.uxmessentials.messaging.application.port;

import java.util.List;
import java.util.Set;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface SocialSpyStore {

    boolean isSpying(PlayerRef who);

    boolean toggle(PlayerRef who);

    boolean toggleTarget(PlayerRef spy, PlayerRef target);

    default boolean ready(PlayerRef who) {
        return true;
    }

    List<PlayerRef> activeSpies();

    Set<PlayerRef> observersOf(PlayerRef sender, PlayerRef target);
}
