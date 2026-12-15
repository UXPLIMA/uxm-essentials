package com.uxplima.uxmessentials.invrollback.adapter.outbound.api;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.action.UxmFailure;
import com.uxplima.uxmessentials.api.action.UxmInvRollbackActions;
import com.uxplima.uxmessentials.api.action.UxmOutcome;
import com.uxplima.uxmessentials.api.action.UxmResult;
import com.uxplima.uxmessentials.api.view.UxmRestoreDelivery;
import com.uxplima.uxmessentials.invrollback.adapter.inbound.gui.SnapshotRestorer;
import com.uxplima.uxmessentials.invrollback.domain.SnapshotId;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.ApiValues;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InvRollbackActions implements UxmInvRollbackActions {

    private final SnapshotRestorer restorer;
    private final PlayerLookup players;

    public InvRollbackActions(SnapshotRestorer restorer, PlayerLookup players) {
        this.restorer = Objects.requireNonNull(restorer, "restorer");
        this.players = Objects.requireNonNull(players, "players");
    }

    @Override
    public CompletableFuture<UxmOutcome> restore(UUID playerId, UUID snapshotId) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(snapshotId, "snapshotId");
        CompletableFuture<UxmOutcome> answer = new CompletableFuture<>();
        restorer.restore(
                ApiValues.subject(players, playerId),
                SnapshotId.of(snapshotId),
                outcome -> answer.complete(translate(outcome)));
        return answer;
    }

    @Override
    public CompletableFuture<UxmResult<UxmRestoreDelivery>> restoreOrKeep(UUID playerId, UUID snapshotId) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(snapshotId, "snapshotId");
        CompletableFuture<UxmResult<UxmRestoreDelivery>> answer = new CompletableFuture<>();
        restorer.restoreOrKeep(
                ApiValues.subject(players, playerId),
                SnapshotId.of(snapshotId),
                outcome -> answer.complete(delivery(outcome)));
        return answer;
    }

    private static UxmResult<UxmRestoreDelivery> delivery(SnapshotRestorer.Outcome outcome) {
        if (outcome instanceof SnapshotRestorer.Outcome.Restored) {
            return UxmResult.ok(UxmRestoreDelivery.APPLIED);
        }
        if (outcome instanceof SnapshotRestorer.Outcome.Kept) {
            return UxmResult.ok(UxmRestoreDelivery.KEPT);
        }
        if (outcome instanceof SnapshotRestorer.Outcome.Gone) {
            return UxmResult.failed(UxmFailure.NOT_FOUND, "no snapshot with that id is held any more");
        }
        return UxmResult.failed(UxmFailure.FAILED, "the restore could be neither applied nor kept");
    }

    private static UxmOutcome translate(SnapshotRestorer.Outcome outcome) {
        if (outcome instanceof SnapshotRestorer.Outcome.Restored) {
            return UxmOutcome.ok();
        }
        if (outcome instanceof SnapshotRestorer.Outcome.Gone) {
            return UxmOutcome.failed(UxmFailure.NOT_FOUND, "no snapshot with that id is held any more");
        }
        return UxmOutcome.failed(UxmFailure.PLAYER_OFFLINE, "the player is not online to receive the snapshot");
    }
}
