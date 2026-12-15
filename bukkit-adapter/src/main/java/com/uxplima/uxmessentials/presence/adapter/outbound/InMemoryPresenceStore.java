package com.uxplima.uxmessentials.presence.adapter.outbound;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

import com.uxplima.uxmessentials.presence.application.port.PresenceStore;
import com.uxplima.uxmessentials.presence.domain.PlayerPresence;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InMemoryPresenceStore implements PresenceStore {

    private final ConcurrentHashMap<UUID, Entry> presences = new ConcurrentHashMap<>();
    private final Clock clock;
    private final Predicate<UUID> vanishLookup;

    public InMemoryPresenceStore(Clock clock, Predicate<UUID> vanishLookup) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.vanishLookup = Objects.requireNonNull(vanishLookup, "vanishLookup");
    }

    @Override
    public PlayerPresence current(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        PlayerPresence base = presences
                .computeIfAbsent(who.uuid(), id -> new Entry(who, PlayerPresence.active(clock.instant())))
                .presence();
        return vanishLookup.test(who.uuid()) ? base.vanish() : base;
    }

    @Override
    public PlayerPresence update(PlayerRef who, UnaryOperator<PlayerPresence> mutator) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(mutator, "mutator");
        return presences
                .compute(who.uuid(), (id, existing) -> {
                    PlayerPresence base =
                            existing == null ? PlayerPresence.active(clock.instant()) : existing.presence();
                    return new Entry(
                            who, Objects.requireNonNull(mutator.apply(base), "mutator produced a null presence"));
                })
                .presence();
    }

    @Override
    public void forget(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        presences.remove(who.uuid());
    }

    @Override
    public Map<PlayerRef, PlayerPresence> snapshotAll() {
        Map<PlayerRef, PlayerPresence> copy = new HashMap<>();
        presences.values().forEach(entry -> copy.put(entry.who(), entry.presence()));
        return Map.copyOf(copy);
    }

    public void clear() {
        presences.clear();
    }

    private record Entry(PlayerRef who, PlayerPresence presence) {}
}
