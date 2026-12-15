package com.uxplima.uxmessentials.kits.adapter.outbound.api;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.action.UxmFailure;
import com.uxplima.uxmessentials.api.action.UxmKitActions;
import com.uxplima.uxmessentials.api.action.UxmOutcome;
import com.uxplima.uxmessentials.kits.application.ClaimKit;
import com.uxplima.uxmessentials.kits.application.port.KitGranter;
import com.uxplima.uxmessentials.kits.application.port.KitRepository;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitError;
import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.ApiValues;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KitActions implements UxmKitActions {

    private final KitRepository repository;
    private final KitGranter granter;
    private final ClaimKit claim;
    private final PlayerLookup players;
    private final Scheduler scheduler;

    public KitActions(
            KitRepository repository, KitGranter granter, ClaimKit claim, PlayerLookup players, Scheduler scheduler) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.granter = Objects.requireNonNull(granter, "granter");
        this.claim = Objects.requireNonNull(claim, "claim");
        this.players = Objects.requireNonNull(players, "players");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public CompletableFuture<UxmOutcome> give(UUID playerId, String kitId) {
        return onRecipient(playerId, kitId, (recipient, kit) -> {
            granter.grant(recipient, kit);
            return CompletableFuture.completedFuture(UxmOutcome.ok());
        });
    }

    @Override
    public CompletableFuture<UxmOutcome> claim(UUID playerId, String kitId) {
        return onRecipient(
                playerId,
                kitId,
                (recipient, kit) -> claim.claim(recipient, kit.id())
                        .thenApply((Result<Unit, KitError> result) ->
                                result.isErr() ? UxmOutcome.failed(failure(result.errorOrThrow())) : UxmOutcome.ok()));
    }

    private CompletableFuture<UxmOutcome> onRecipient(UUID playerId, String kitId, Handout hand) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(kitId, "kitId");
        if (!players.isOnline(playerId)) {
            return CompletableFuture.completedFuture(
                    UxmOutcome.failed(UxmFailure.PLAYER_OFFLINE, "the player is not online to receive the kit"));
        }
        Optional<KitDefinition> kit = parse(kitId).flatMap(repository::find);
        if (kit.isEmpty()) {
            return CompletableFuture.completedFuture(
                    UxmOutcome.failed(UxmFailure.NOT_FOUND, "no kit with the id " + kitId));
        }
        PlayerRef recipient = ApiValues.subject(players, playerId);
        CompletableFuture<UxmOutcome> answer = new CompletableFuture<>();
        scheduler.onEntity(
                recipient,
                () -> {
                    try {
                        var unused = hand.apply(recipient, kit.get()).whenComplete((outcome, failure) -> {
                            if (failure != null) {
                                answer.completeExceptionally(failure);
                            } else {
                                answer.complete(outcome);
                            }
                        });
                    } catch (RuntimeException failure) {
                        answer.completeExceptionally(failure);
                    }
                },
                () -> answer.complete(UxmOutcome.failed(
                        UxmFailure.PLAYER_OFFLINE, "the player left before the kit could be handed over")));
        return answer;
    }

    private static UxmFailure failure(KitError error) {
        return switch (error) {
            case NOT_FOUND, NONE_DEFINED -> UxmFailure.of(UxmFailure.NOT_FOUND, "no kit by that id");
            case CANNOT_AFFORD -> UxmFailure.of(UxmFailure.INSUFFICIENT_FUNDS, "the player cannot pay for the kit");
            case VETOED, CANCELLED -> UxmFailure.of(UxmFailure.CANCELLED, "another plugin refused it");
            case PLAYER_LEFT ->
                UxmFailure.of(UxmFailure.PLAYER_OFFLINE, "the player left before the kit could be handed over");
            default ->
                UxmFailure.of(
                        UxmFailure.REFUSED, "kits refused it: " + error.name().toLowerCase(java.util.Locale.ROOT));
        };
    }

    private static Optional<KitId> parse(String kitId) {
        try {
            return Optional.of(KitId.of(kitId));
        } catch (IllegalArgumentException rejected) {
            return Optional.empty();
        }
    }

    @FunctionalInterface
    private interface Handout {

        CompletableFuture<UxmOutcome> apply(PlayerRef recipient, KitDefinition kit);
    }
}
