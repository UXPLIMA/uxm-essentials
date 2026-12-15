package com.uxplima.uxmessentials.invrollback.application;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.invrollback.application.port.SnapshotRepository;
import com.uxplima.uxmessentials.invrollback.domain.RetentionPolicy;

public final class PruneSnapshots {

    private final SnapshotRepository repository;
    private final RetentionPolicy policy;

    public PruneSnapshots(SnapshotRepository repository, RetentionPolicy policy) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    public int sweep(Instant now) {
        Objects.requireNonNull(now, "now");
        int removed = 0;
        if (policy.maxPerPlayer() > 0) {
            for (UUID owner : repository.owners()) {
                removed += repository.deleteBeyondCount(owner, policy.maxPerPlayer());
            }
        }
        if (policy.maxAgeDays() > 0) {
            removed += repository.deleteOlderThan(now.minus(Duration.ofDays(policy.maxAgeDays())));
        }
        return removed;
    }
}
