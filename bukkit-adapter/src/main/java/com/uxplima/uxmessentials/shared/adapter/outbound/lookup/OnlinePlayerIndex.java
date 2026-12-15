package com.uxplima.uxmessentials.shared.adapter.outbound.lookup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class OnlinePlayerIndex {

    private record Session(PlayerRef player, Object key) {}

    private final Map<UUID, Session> byId = new ConcurrentHashMap<>();
    private final Map<String, List<PlayerRef>> byName = new ConcurrentHashMap<>();

    public void joined(PlayerRef player, Object session) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(session, "session");
        Session previous = byId.put(player.uuid(), new Session(player, session));
        if (previous != null) {
            unlink(previous.player());
        }
        byName.compute(key(player.name()), (name, current) -> {
            List<PlayerRef> next = current == null ? new ArrayList<>() : new ArrayList<>(current);
            next.remove(player);
            next.add(player);
            return List.copyOf(next);
        });
    }

    public void left(UUID uuid, Object session) {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(session, "session");
        byId.computeIfPresent(uuid, (id, current) -> {
            if (current.key() != session) {
                return current;
            }
            unlink(current.player());
            return null;
        });
    }

    public boolean isOnline(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        return byId.containsKey(uuid);
    }

    public Optional<PlayerRef> byUuid(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        return Optional.ofNullable(byId.get(uuid)).map(Session::player);
    }

    public List<PlayerRef> byName(String name) {
        Objects.requireNonNull(name, "name");
        return byName.getOrDefault(key(name.strip()), List.of());
    }

    private void unlink(PlayerRef player) {
        byName.computeIfPresent(key(player.name()), (name, current) -> {
            List<PlayerRef> next = new ArrayList<>(current);
            next.remove(player);
            return next.isEmpty() ? null : List.copyOf(next);
        });
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
