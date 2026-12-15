package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.ModerationError;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerUnbanned;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class Unban {

    private final ModerationRepository repository;
    private final Notifier notifier;
    private final ModerationAudit audit;
    private final SanctionHistoryRecorder history;
    private final DomainEventPublisher events;
    private final Clock clock;

    public Unban(
            ModerationRepository repository,
            Notifier notifier,
            ModerationAudit audit,
            SanctionHistoryRecorder history,
            DomainEventPublisher events,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.history = Objects.requireNonNull(history, "history");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Result<Unit, ModerationError> unban(PlayerRef actor, PlayerRef target) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        if (!(repository.loadTempban(target) instanceof TempbanState.Active)) {
            audit.unbanned(actor, target, false);
            notifier.send(actor, ModerationError.NOT_BANNED.messageKey());
            return Result.err(ModerationError.NOT_BANNED);
        }
        repository.saveTempban(target, TempbanState.none());
        history.unban(actor, target);
        events.publish(new PlayerUnbanned(target, clock.instant()));
        audit.unbanned(actor, target, true);
        notifier.send(actor, ModerationMessageKey.BAN_LIFTED, Map.of("player", target.name()));
        return Result.ok();
    }
}
