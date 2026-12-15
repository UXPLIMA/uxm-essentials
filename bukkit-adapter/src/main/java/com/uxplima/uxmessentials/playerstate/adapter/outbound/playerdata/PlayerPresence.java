package com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class PlayerPresence {

    static final Duration JOINING_FOR = Duration.ofSeconds(60);

    private static final PlayerPresence SHARED = new PlayerPresence(Clock.systemUTC(), PlayerPresence::listed);

    private final Clock clock;
    private final Predicate<UUID> listed;
    private final Map<UUID, Instant> joining = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> connected = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> uncounted = new ConcurrentHashMap<>();

    public PlayerPresence(Clock clock) {
        this(clock, player -> false);
    }

    PlayerPresence(Clock clock, Predicate<UUID> listed) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.listed = Objects.requireNonNull(listed, "listed");
    }

    public static PlayerPresence shared() {
        return SHARED;
    }

    void joining(UUID player) {
        joining.put(player, clock.instant());
    }

    public void validated(UUID player) {
        connected.merge(player, 1, Integer::sum);
        joining.remove(player);
    }

    public void refused(UUID player) {
        joining.remove(player);
    }

    public void turnedAway(UUID player) {
        joining.remove(player);
        uncounted.merge(player, 1, Integer::sum);
    }

    public void closed(UUID player) {
        boolean[] skipped = {false};
        uncounted.computeIfPresent(player, (id, closes) -> {
            skipped[0] = true;
            return closes > 1 ? closes - 1 : null;
        });
        if (!skipped[0]) {
            connected.computeIfPresent(player, (id, connections) -> connections > 1 ? connections - 1 : null);
        }
    }

    private static boolean listed(UUID player) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getUniqueId().equals(player)) {
                return true;
            }
        }
        return false;
    }

    public void adopt(UUID player) {
        connected.merge(Objects.requireNonNull(player, "player"), 1, Math::max);
    }

    public boolean present(UUID player) {
        if (connected.containsKey(player) || listed.test(player)) {
            return true;
        }
        Instant since = joining.get(player);
        if (since == null) {
            return false;
        }
        if (since.plus(JOINING_FOR).isAfter(clock.instant())) {
            return true;
        }
        joining.remove(player, since);
        return false;
    }
}
