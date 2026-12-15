package com.uxplima.uxmessentials.moderation.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.domain.SanctionAction;
import com.uxplima.uxmessentials.moderation.domain.SanctionHistoryEntry;

public interface SanctionHistory {

    void append(SanctionHistoryEntry entry);

    default void appendAll(List<SanctionHistoryEntry> entries) {
        entries.forEach(this::append);
    }

    List<SanctionHistoryEntry> banHistory(UUID target, int limit);

    List<SanctionHistoryEntry> muteHistory(UUID target, int limit);

    List<SanctionHistoryEntry> recentForTarget(UUID target, int limit);

    List<SanctionHistoryEntry> recentByActor(UUID actor, int limit);

    List<SanctionHistoryEntry> revocableByActor(UUID actor, int limit);

    List<Tally> countsSince(Instant threshold, Optional<UUID> actor);

    record Tally(Optional<UUID> actor, String actorName, SanctionAction action, int count, Instant latest) {

        public Tally {
            Objects.requireNonNull(actor, "actor");
            Objects.requireNonNull(actorName, "actorName");
            Objects.requireNonNull(action, "action");
            Objects.requireNonNull(latest, "latest");
        }
    }
}
