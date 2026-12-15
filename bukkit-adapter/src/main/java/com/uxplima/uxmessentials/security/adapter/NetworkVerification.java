package com.uxplima.uxmessentials.security.adapter;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.adapter.outbound.bus.RemoteSyncListener;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.StaffActions;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.StaffActionFrame.Action;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NetworkVerification {

    private final VerificationController local;
    private final PlayerLookup here;
    private final NetworkPresence presence;
    private final StaffActions actions;

    public NetworkVerification(
            VerificationController local, PlayerLookup here, NetworkPresence presence, StaffActions actions) {
        this.local = Objects.requireNonNull(local, "local");
        this.here = Objects.requireNonNull(here, "here");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.actions = Objects.requireNonNull(actions, "actions");
    }

    public void forceReverify(PlayerRef target, String actorName) {
        Optional<String> elsewhere = elsewhere(target);
        if (elsewhere.isPresent()) {
            actions.send(Action.SECURITY_FORCE, elsewhere.get(), target, actorName, Map.of());
        } else {
            local.forceReverify(target);
        }
    }

    public void onAccessRevoked(PlayerRef target, String actorName) {
        Optional<String> elsewhere = elsewhere(target);
        if (elsewhere.isPresent()) {
            actions.send(Action.SECURITY_REVOKED, elsewhere.get(), target, actorName, Map.of());
        } else {
            local.onAccessRevoked(target);
        }
    }

    public RemoteSyncListener[] listeners() {
        String server = actions.serverId();
        return new RemoteSyncListener[] {
            StaffActions.listener(
                    server,
                    Action.SECURITY_FORCE,
                    frame -> onlyHere(frame.target()).ifPresent(local::forceReverify)),
            StaffActions.listener(
                    server,
                    Action.SECURITY_REVOKED,
                    frame -> onlyHere(frame.target()).ifPresent(local::onAccessRevoked))
        };
    }

    private Optional<String> elsewhere(PlayerRef target) {
        if (here.isOnline(target.uuid())) {
            return Optional.empty();
        }
        String local = presence.localServer();
        return presence.find(target.uuid()).map(OnlinePlayer::server).filter(server -> !server.equals(local));
    }

    private Optional<PlayerRef> onlyHere(UUID uuid) {
        return here.isOnline(uuid) ? here.findByUuid(uuid) : Optional.empty();
    }
}
