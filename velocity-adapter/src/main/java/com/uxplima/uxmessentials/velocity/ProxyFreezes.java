package com.uxplima.uxmessentials.velocity;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

import com.uxplima.uxmessentials.shared.network.FrameSeal;
import com.uxplima.uxmessentials.shared.network.FreezeChanged;
import com.uxplima.uxmessentials.shared.network.FreezeReset;
import com.uxplima.uxmessentials.shared.network.NetworkMessage;
import com.uxplima.uxmessentials.shared.network.NetworkMessageCodec;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class ProxyFreezes {

    static final Duration RELEASE_MEMORY = Duration.ofMinutes(5);

    private final Map<UUID, Change> latest = new ConcurrentHashMap<>();
    private final LongSupplier clock;

    ProxyFreezes(LongSupplier clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    void observe(byte[] frame, String sourceServer) {
        Objects.requireNonNull(frame, "frame");
        Objects.requireNonNull(sourceServer, "sourceServer");
        boolean change = NetworkMessageCodec.isType(frame, NetworkMessage.MessageType.FREEZE_CHANGED);
        if (!change && !NetworkMessageCodec.isType(frame, NetworkMessage.MessageType.FREEZE_RESET)) {
            return;
        }
        NetworkMessage message;
        try {
            message = NetworkMessageCodec.decode(FrameSeal.frame(frame));
        } catch (IllegalArgumentException malformed) {
            return;
        }
        long now = clock.getAsLong();
        latest.values().removeIf(held -> !held.frozen() && now - held.seenAt() > RELEASE_MEMORY.toMillis());
        if (message instanceof FreezeChanged freeze) {
            String heldOn = freeze.heldOn().isBlank() ? sourceServer : freeze.heldOn();
            Change next = new Change(freeze.frozen(), heldOn, freeze.changedAtMillis(), now);
            latest.merge(freeze.target(), next, (held, incoming) -> incoming.at() < held.at() ? held : incoming);
        } else if (message instanceof FreezeReset reset) {
            latest.values()
                    .removeIf(held ->
                            held.frozen() && held.server().equals(sourceServer) && held.at() < reset.clearedAtMillis());
        }
    }

    Optional<String> frozenOn(UUID player) {
        Objects.requireNonNull(player, "player");
        Change change = latest.get(player);
        return change == null || !change.frozen() ? Optional.empty() : Optional.of(change.server());
    }

    private record Change(boolean frozen, String server, long at, long seenAt) {}
}
