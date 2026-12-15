package com.uxplima.uxmessentials.guard.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.guard.domain.HistoryEntry;
import com.uxplima.uxmessentials.guard.domain.Region;
import com.uxplima.uxmessentials.guard.domain.RegionKey;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import org.jspecify.annotations.Nullable;

public interface GuardStore {

    List<Region> load(Set<ServerScope> scopes);

    Optional<Region> find(ServerScope scope, RegionKey key);

    HistoryEntry write(@Nullable Region before, @Nullable Region after, String actor, String change);

    List<HistoryEntry> history(@Nullable RegionKey key, int offset, int limit);

    Optional<HistoryEntry> historyEntry(long id);

    long stamp(Set<ServerScope> scopes);

    void logDenials(List<Denial> denials);

    List<Denial> denials(@Nullable DenialPlayer player, @Nullable String region, int offset, int limit);

    void pruneDenials(Instant before);

    record Denial(
            Instant at,
            Optional<UUID> playerId,
            String player,
            String world,
            int x,
            int y,
            int z,
            String region,
            String action) {

        public Denial {
            Objects.requireNonNull(playerId, "playerId");
        }
    }

    record DenialPlayer(Optional<UUID> account, String name) {

        public DenialPlayer {
            Objects.requireNonNull(account, "account");
            Objects.requireNonNull(name, "name");
        }
    }
}
