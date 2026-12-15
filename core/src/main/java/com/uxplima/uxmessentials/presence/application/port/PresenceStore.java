package com.uxplima.uxmessentials.presence.application.port;

import java.util.function.UnaryOperator;

import com.uxplima.uxmessentials.presence.domain.PlayerPresence;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PresenceStore {

    PlayerPresence current(PlayerRef who);

    PlayerPresence update(PlayerRef who, UnaryOperator<PlayerPresence> mutator);

    void forget(PlayerRef who);

    java.util.Map<PlayerRef, PlayerPresence> snapshotAll();
}
