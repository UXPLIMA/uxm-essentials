package com.uxplima.uxmessentials.moderation.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

final class LiveTargetCheck {

    private final NetworkPresence presence;

    LiveTargetCheck(NetworkPresence presence) {
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    Optional<String> elsewhere(PlayerRef target) {
        String here = presence.localServer();
        return presence.find(target.uuid()).map(OnlinePlayer::server).filter(server -> !server.equals(here));
    }
}
