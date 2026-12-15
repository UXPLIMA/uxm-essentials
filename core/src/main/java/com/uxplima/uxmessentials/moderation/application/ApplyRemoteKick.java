package com.uxplima.uxmessentials.moderation.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public final class ApplyRemoteKick {

    private final Sanctions sanctions;
    private final NetworkPresence network;
    private final Notifier notifier;

    public ApplyRemoteKick(Sanctions sanctions, NetworkPresence network, Notifier notifier) {
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
        this.network = Objects.requireNonNull(network, "network");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void onKick(PlayerRef target, Optional<String> reason) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(reason, "reason");
        String here = network.localServer();
        boolean connectedHere = network.find(target.uuid())
                .filter(online -> online.server().equals(here))
                .isPresent();
        if (!connectedHere) {
            return;
        }
        MessageKey key = ModerationMessageKey.KICK_KICKED;
        sanctions.kick(target, key, notifier.render(target, key, Map.of("reason", reason.orElse(""))));
    }
}
