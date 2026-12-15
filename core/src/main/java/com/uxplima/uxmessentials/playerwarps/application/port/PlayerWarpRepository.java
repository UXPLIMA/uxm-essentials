package com.uxplima.uxmessentials.playerwarps.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.RatingSummary;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PlayerWarpRepository {

    Optional<PlayerWarp> findByName(PlayerWarpName name);

    Optional<PlayerWarp> findById(PlayerWarpId id);

    List<PlayerWarp> ownedBy(PlayerRef owner);

    List<PlayerWarp> publicOwnedBy(PlayerRef owner);

    default List<PlayerWarp> all() {
        return List.of();
    }

    int count(PlayerRef owner);

    boolean existsByName(PlayerWarpName name);

    PlayerWarpId save(PlayerWarp warp);

    void deleteById(PlayerWarpId id);

    void recordVisit(PlayerWarpId id);

    void updateRating(PlayerWarpId id, RatingSummary summary);

    void refreshFavouriteCount(PlayerWarpId id);

    default List<PlayerWarp> dueForRent(Instant now, int limit) {
        return List.of();
    }

    default List<PlayerWarp> suspendedForRent(int limit) {
        return List.of();
    }

    default List<PlayerWarp> archivedForRent(Instant cutoff, Optional<RentArchiveCursor> after, int limit) {
        return List.of();
    }

    default boolean deleteIfArchivedForRent(PlayerWarpId id, Instant cutoff) {
        return false;
    }

    default List<RentReminderCandidate> remindableForRent(Instant now, Instant horizon, int maxStage, int limit) {
        return List.of();
    }

    default void markRentReminded(PlayerWarpId id, int stage) {}

    default Optional<List<PlayerWarp>> peekOwned(PlayerRef owner) {
        return Optional.empty();
    }

    default Optional<Instant> sponsorCooldownUntil(PlayerWarpId id) {
        return Optional.empty();
    }

    default int activeSponsorCount(PlayerRef owner, Instant now) {
        return 0;
    }

    default Set<Integer> activeSponsorSlots(Instant now) {
        return Set.of();
    }

    default List<PlayerWarp> expiredSponsorships(Instant now, int limit) {
        return List.of();
    }

    default void expireSponsorship(PlayerWarpId id, Instant cooldownUntil) {}
}
