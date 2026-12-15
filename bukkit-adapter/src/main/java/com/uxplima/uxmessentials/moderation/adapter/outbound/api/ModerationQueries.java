package com.uxplima.uxmessentials.moderation.adapter.outbound.api;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.query.UxmModerationQuery;
import com.uxplima.uxmessentials.api.view.UxmIssuer;
import com.uxplima.uxmessentials.api.view.UxmSanction;
import com.uxplima.uxmessentials.api.view.UxmSanctionAction;
import com.uxplima.uxmessentials.api.view.UxmSanctionKind;
import com.uxplima.uxmessentials.api.view.UxmSanctionRecord;
import com.uxplima.uxmessentials.api.view.UxmWarn;
import com.uxplima.uxmessentials.moderation.application.Ban;
import com.uxplima.uxmessentials.moderation.application.SanctionReasons;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.SanctionHistory;
import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.JailState;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.moderation.domain.SanctionAction;
import com.uxplima.uxmessentials.moderation.domain.SanctionHistoryEntry;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.moderation.domain.Warn;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.ApiValues;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.AsyncQueries;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ModerationQueries implements UxmModerationQuery {

    private final ModerationRepository repository;
    private final SanctionHistory history;
    private final PlayerLookup players;
    private final Scheduler scheduler;
    private final Messages messages;
    private final Clock clock;

    public ModerationQueries(
            ModerationRepository repository,
            SanctionHistory history,
            PlayerLookup players,
            Scheduler scheduler,
            Messages messages,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.history = Objects.requireNonNull(history, "history");
        this.players = Objects.requireNonNull(players, "players");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public CompletableFuture<Optional<UxmSanction>> ban(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return AsyncQueries.supply(scheduler, () -> {
            Instant now = clock.instant();
            TempbanState state = repository.loadTempban(subject(playerId));
            if (!(state instanceof TempbanState.Active active) || !state.isActiveAt(now)) {
                return Optional.empty();
            }
            return Optional.of(view(messages, playerId, active));
        });
    }

    @Override
    public CompletableFuture<Optional<UxmSanction>> mute(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return AsyncQueries.supply(scheduler, () -> {
            Instant now = clock.instant();
            MuteState state = repository.loadMute(subject(playerId));
            if (!state.isActiveAt(now)) {
                return Optional.empty();
            }
            return view(messages, playerId, state);
        });
    }

    @Override
    public CompletableFuture<Optional<UxmSanction>> jail(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return AsyncQueries.supply(scheduler, () -> {
            Instant now = clock.instant();
            JailState state = repository.loadJail(subject(playerId));
            if (!(state instanceof JailState.Active active) || !state.isActiveAt(now)) {
                return Optional.empty();
            }
            return Optional.of(view(playerId, active));
        });
    }

    @Override
    public CompletableFuture<List<UxmWarn>> warns(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return AsyncQueries.supply(
                scheduler,
                () -> repository.warns(subject(playerId), clock.instant()).stream()
                        .map(ModerationQueries::view)
                        .toList());
    }

    @Override
    public CompletableFuture<List<UxmSanctionRecord>> history(UUID playerId, int limit) {
        Objects.requireNonNull(playerId, "playerId");
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be at least one: " + limit);
        }
        return AsyncQueries.supply(
                scheduler,
                () -> history.recentForTarget(playerId, limit).stream()
                        .map(entry -> view(messages, entry))
                        .toList());
    }

    private PlayerRef subject(UUID playerId) {
        return ApiValues.subject(players, playerId);
    }

    static UxmWarn view(Warn warn) {
        return new UxmWarn(issuer(warn.issuer()), warn.reason(), warn.issuedAt(), warn.expiresAt());
    }

    static UxmSanction view(Messages messages, UUID playerId, TempbanState.Active ban) {
        return new UxmSanction(
                UxmSanctionKind.BAN,
                playerId,
                issuer(ban.issuer()),
                reason(messages, ban.reason(), ban.drawnReason()),
                ban.issuedAt(),
                Ban.endOf(ban));
    }

    static Optional<UxmSanction> view(Messages messages, UUID playerId, MuteState mute) {
        return switch (mute) {
            case MuteState.Permanent permanent ->
                Optional.of(new UxmSanction(
                        UxmSanctionKind.MUTE,
                        playerId,
                        issuer(permanent.issuer()),
                        reason(messages, permanent.reason(), permanent.drawnReason()),
                        permanent.issuedAt(),
                        Optional.empty()));
            case MuteState.Timed timed ->
                Optional.of(new UxmSanction(
                        UxmSanctionKind.MUTE,
                        playerId,
                        issuer(timed.issuer()),
                        reason(messages, timed.reason(), timed.drawnReason()),
                        timed.issuedAt(),
                        Optional.of(timed.until())));
            case MuteState.None ignored -> Optional.empty();
        };
    }

    static UxmSanction view(UUID playerId, JailState.Active sentence) {
        return new UxmSanction(
                UxmSanctionKind.JAIL,
                playerId,
                issuer(sentence.issuer()),
                sentence.reason(),
                sentence.issuedAt(),
                sentence.until());
    }

    private static UxmSanctionRecord view(Messages messages, SanctionHistoryEntry entry) {
        return new UxmSanctionRecord(
                action(entry.action()),
                entry.target(),
                issuer(entry.actor()),
                reason(messages, entry.reason(), entry.drawnReason()),
                entry.at(),
                entry.expiry());
    }

    static Optional<String> reason(Messages messages, Optional<String> text, Optional<DrawnReason> drawn) {
        return SanctionReasons.read(messages, SanctionReasons.NO_READER, text, drawn);
    }

    private static UxmIssuer issuer(Issuer issuer) {
        return new UxmIssuer(issuer.uuid(), issuer.name());
    }

    private static UxmSanctionAction action(SanctionAction action) {
        return switch (action) {
            case BAN -> UxmSanctionAction.BAN;
            case UNBAN -> UxmSanctionAction.UNBAN;
            case MUTE -> UxmSanctionAction.MUTE;
            case UNMUTE -> UxmSanctionAction.UNMUTE;
            case WARN -> UxmSanctionAction.WARN;
            case KICK -> UxmSanctionAction.KICK;
        };
    }
}
