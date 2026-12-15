package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.JailState;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerUnjailed;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class JailCountdown {

    private final ModerationRepository repository;
    private final Sanctions sanctions;
    private final JailTransfer transfer;
    private final ModerationAudit audit;
    private final DomainEventPublisher events;
    private final Clock clock;

    public JailCountdown(
            ModerationRepository repository,
            Sanctions sanctions,
            JailTransfer transfer,
            ModerationAudit audit,
            DomainEventPublisher events,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
        this.transfer = Objects.requireNonNull(transfer, "transfer");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public boolean onJoin(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (repository.loadJail(who) instanceof JailState.Active active && active.isActiveAt(clock.instant())) {
            transfer.send(who, active.jail());
            return true;
        }
        return false;
    }

    public void onTick(PlayerRef who, Duration onlineElapsed) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(onlineElapsed, "onlineElapsed");
        if (!(repository.loadJail(who) instanceof JailState.Active active) || !active.isOnlineTimed()) {
            return;
        }
        JailState.Active advanced = active.tickOnline(onlineElapsed);
        if (advanced.isServed()) {
            release(who);
        } else {
            repository.saveJail(who, advanced);
        }
    }

    private void release(PlayerRef who) {
        Instant now = clock.instant();
        repository.saveJail(who, JailState.none());
        sanctions.releaseFromJail(who);
        events.publish(new PlayerUnjailed(who, now));
        audit.unjailed(SYSTEM_ACTOR, who, true, java.util.Optional.of("served"));
    }

    private static final PlayerRef SYSTEM_ACTOR = PlayerRef.system("system");
}
