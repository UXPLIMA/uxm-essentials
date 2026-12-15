package com.uxplima.uxmessentials.communication.application;

import java.time.Duration;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.communication.domain.ServerSwitchPolicy;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;

public final class ServerSwitches {

    private final NetworkPresence presence;
    private final Supplier<ServerSwitchPolicy> policy;
    private final BooleanSupplier networked;

    public ServerSwitches(NetworkPresence presence, Supplier<ServerSwitchPolicy> policy, BooleanSupplier networked) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.networked = Objects.requireNonNull(networked, "networked");
    }

    public boolean hidesJoin(UUID player) {
        Objects.requireNonNull(player, "player");
        ServerSwitchPolicy now = policy.get();
        return hides(now) && presence.cameFrom(player, now.window()).isPresent();
    }

    public boolean holdsQuit() {
        ServerSwitchPolicy now = policy.get();
        return hides(now) && !now.window().isZero();
    }

    public Duration quitWait() {
        return policy.get().window();
    }

    public boolean showsHeldQuit(UUID player) {
        return presence.find(Objects.requireNonNull(player, "player")).isEmpty();
    }

    public int count(int serverCount, UUID player, boolean joining) {
        Objects.requireNonNull(player, "player");
        if (!networked.getAsBoolean() || !policy.get().networkCount()) {
            return serverCount;
        }
        Set<UUID> everyone = new HashSet<>();
        for (OnlinePlayer online : presence.online()) {
            everyone.add(online.player().uuid());
        }
        if (joining) {
            everyone.add(player);
        } else {
            everyone.remove(player);
        }
        return everyone.size();
    }

    private boolean hides(ServerSwitchPolicy now) {
        return networked.getAsBoolean() && now.hideSwitches();
    }
}
