package com.uxplima.uxmessentials.playerstate.adapter.outbound;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

import com.uxplima.uxmessentials.playerstate.application.port.PlayerStateStore;
import com.uxplima.uxmessentials.playerstate.domain.PlayerStateSnapshot;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InMemoryPlayerStateStore implements PlayerStateStore {

    private final ConcurrentHashMap<UUID, PlayerStateSnapshot> snapshots = new ConcurrentHashMap<>();

    @Override
    public PlayerStateSnapshot current(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return snapshots.computeIfAbsent(who.uuid(), id -> PlayerStateSnapshot.initial());
    }

    @Override
    public PlayerStateSnapshot update(PlayerRef who, UnaryOperator<PlayerStateSnapshot> mutator) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(mutator, "mutator");
        return snapshots.compute(who.uuid(), (id, existing) -> {
            PlayerStateSnapshot base = existing == null ? PlayerStateSnapshot.initial() : existing;
            return Objects.requireNonNull(mutator.apply(base), "mutator produced a null snapshot");
        });
    }

    @Override
    public void forget(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        snapshots.remove(who.uuid());
    }
}
