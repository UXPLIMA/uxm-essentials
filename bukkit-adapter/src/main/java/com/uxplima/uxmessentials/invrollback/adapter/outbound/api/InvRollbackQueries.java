package com.uxplima.uxmessentials.invrollback.adapter.outbound.api;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.query.UxmInvRollbackQuery;
import com.uxplima.uxmessentials.api.view.UxmSnapshot;
import com.uxplima.uxmessentials.invrollback.application.port.SnapshotRepository;
import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.AsyncQueries;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InvRollbackQueries implements UxmInvRollbackQuery {

    private final SnapshotRepository repository;
    private final Scheduler scheduler;

    public InvRollbackQueries(SnapshotRepository repository, Scheduler scheduler) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public CompletableFuture<List<UxmSnapshot>> of(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return AsyncQueries.supply(
                scheduler,
                () -> repository.list(playerId).stream()
                        .map(InvRollbackQueries::view)
                        .toList());
    }

    private static UxmSnapshot view(Snapshot snapshot) {
        return new UxmSnapshot(
                snapshot.id().value(),
                snapshot.owner(),
                InvRollbackEventBridges.cause(snapshot.cause()),
                snapshot.createdAt());
    }
}
