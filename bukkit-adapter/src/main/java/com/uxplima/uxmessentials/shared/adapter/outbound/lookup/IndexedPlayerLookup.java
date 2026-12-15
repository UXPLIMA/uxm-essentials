package com.uxplima.uxmessentials.shared.adapter.outbound.lookup;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.PlayerNameIndex;
import com.uxplima.uxmessentials.shared.domain.NameCase;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class IndexedPlayerLookup implements PlayerLookup {

    private final OfflineProfiles offline;
    private final PlayerNameIndex index;
    private final OnlinePlayerIndex online;
    private final Supplier<NameCase> names;
    private final BooleanSupplier onTick;

    public IndexedPlayerLookup(
            OfflineProfiles offline,
            PlayerNameIndex index,
            OnlinePlayerIndex online,
            Supplier<NameCase> names,
            BooleanSupplier onTick) {
        this.offline = Objects.requireNonNull(offline, "offline");
        this.index = Objects.requireNonNull(index, "index");
        this.online = Objects.requireNonNull(online, "online");
        this.names = Objects.requireNonNull(names, "names");
        this.onTick = Objects.requireNonNull(onTick, "onTick");
    }

    @Override
    public NameCase nameCase() {
        return names.get();
    }

    @Override
    public Optional<PlayerRef> findOnlineByName(String name) {
        return matchOnlineByName(name).player();
    }

    @Override
    public Optional<PlayerRef> findByName(String name) {
        return matchByName(name).player();
    }

    @Override
    public NameMatch matchOnlineByName(String name) {
        Objects.requireNonNull(name, "name");
        List<PlayerRef> connected = online.byName(name);
        if (names.get() == NameCase.INSENSITIVE) {
            return connected.isEmpty() ? NameMatch.unknown() : NameMatch.found(connected.getLast());
        }
        NameMatch match = matchSpelling(name.strip(), connected, !onTick.getAsBoolean());
        if (match instanceof NameMatch.Found found
                && !online.isOnline(found.ref().uuid())) {
            return NameMatch.unknown();
        }
        return match;
    }

    @Override
    public NameMatch matchByName(String name) {
        return match(name, !onTick.getAsBoolean());
    }

    @Override
    public NameMatch matchByNameFromMemory(String name) {
        return match(name, false);
    }

    private NameMatch match(String name, boolean mayReadStore) {
        Objects.requireNonNull(name, "name");
        List<PlayerRef> connected = online.byName(name);
        if (names.get() == NameCase.INSENSITIVE) {
            if (!connected.isEmpty()) {
                return NameMatch.found(connected.getLast());
            }
            List<PlayerRef> known = mayReadStore ? index.storedUnder(name) : index.byName(name);
            if (!known.isEmpty()) {
                return NameMatch.found(known.getFirst());
            }
            return mayReadStore ? NameMatch.of(offline.byName(name)) : NameMatch.unknown();
        }
        String typed = name.strip();
        NameMatch match = matchSpelling(typed, connected, mayReadStore);
        if (!(match instanceof NameMatch.Unknown) || !mayReadStore) {
            return match;
        }
        return NameMatch.of(offline.byName(typed).filter(found -> found.name().equals(typed)));
    }

    private NameMatch matchSpelling(String typed, List<PlayerRef> connected, boolean mayReadStore) {
        Map<UUID, PlayerRef> candidates = new LinkedHashMap<>();
        for (PlayerRef player : connected.reversed()) {
            candidates.putIfAbsent(player.uuid(), player);
        }
        Optional<PlayerRef> connectedAsTyped = spelledAs(typed, candidates);
        if (connectedAsTyped.isPresent()) {
            return NameMatch.found(connectedAsTyped.get());
        }
        for (PlayerRef player : mayReadStore ? index.storedUnder(typed) : index.byName(typed)) {
            candidates.putIfAbsent(player.uuid(), player);
        }
        Optional<PlayerRef> exact = spelledAs(typed, candidates);
        if (exact.isPresent()) {
            return NameMatch.found(exact.get());
        }
        if (!mayReadStore) {
            if (candidates.size() > 1) {
                return NameMatch.ambiguous(typed, candidates.values());
            }
            return candidates.size() == 1 && !index.shared(typed)
                    ? NameMatch.found(candidates.values().iterator().next())
                    : NameMatch.unknown();
        }
        return switch (candidates.size()) {
            case 0 -> NameMatch.unknown();
            case 1 -> NameMatch.found(candidates.values().iterator().next());
            default -> NameMatch.ambiguous(typed, candidates.values());
        };
    }

    private static Optional<PlayerRef> spelledAs(String typed, Map<UUID, PlayerRef> candidates) {
        for (PlayerRef candidate : candidates.values()) {
            if (candidate.name().equals(typed)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    @Override
    public Optional<PlayerRef> findByUuid(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        Optional<PlayerRef> connected = online.byUuid(uuid);
        if (connected.isPresent()) {
            return connected;
        }
        Optional<PlayerRef> known = onTick.getAsBoolean() ? index.byUuid(uuid) : index.storedByUuid(uuid);
        return known.isPresent() ? known : offline.byUuid(uuid);
    }

    @Override
    public boolean isOnline(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        return online.isOnline(uuid);
    }
}
