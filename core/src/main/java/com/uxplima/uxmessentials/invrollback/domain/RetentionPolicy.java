package com.uxplima.uxmessentials.invrollback.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public record RetentionPolicy(int maxPerPlayer, int maxAgeDays) {

    public List<Snapshot> selectForPruning(List<Snapshot> snapshots, Instant now) {
        Objects.requireNonNull(snapshots, "snapshots");
        Objects.requireNonNull(now, "now");
        List<Snapshot> newestFirst = new ArrayList<>(snapshots);
        newestFirst.sort(Comparator.comparing(Snapshot::createdAt).reversed());
        Instant ageCutoff = maxAgeDays > 0 ? now.minus(Duration.ofDays(maxAgeDays)) : null;
        List<Snapshot> pruned = new ArrayList<>();
        for (int rank = 0; rank < newestFirst.size(); rank++) {
            Snapshot snapshot = newestFirst.get(rank);
            boolean overCount = maxPerPlayer > 0 && rank >= maxPerPlayer;
            boolean overAge = ageCutoff != null && snapshot.createdAt().isBefore(ageCutoff);
            if (overCount || overAge) {
                pruned.add(snapshot);
            }
        }
        return List.copyOf(pruned);
    }
}
