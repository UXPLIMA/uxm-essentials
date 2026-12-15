package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.SeenRecord;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.moderation.domain.event.ModerationEvent;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerTempbanned;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class EnforceRemoteBan {

    private final ModerationRepository repository;
    private final Sanctions sanctions;
    private final Notifier notifier;
    private final Clock clock;
    private final CaseVariantSanctions caseVariants;

    public EnforceRemoteBan(ModerationRepository repository, Sanctions sanctions, Notifier notifier, Clock clock) {
        this(repository, sanctions, notifier, clock, CaseVariantSanctions.none(repository));
    }

    public EnforceRemoteBan(
            ModerationRepository repository,
            Sanctions sanctions,
            Notifier notifier,
            Clock clock,
            CaseVariantSanctions caseVariants) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.caseVariants = Objects.requireNonNull(caseVariants, "caseVariants");
    }

    public void onRemoteBan(UUID target) {
        Objects.requireNonNull(target, "target");
        PlayerRef ref = new PlayerRef(target, target.toString());
        Instant now = clock.instant();
        if (repository.loadTempban(ref) instanceof TempbanState.Active ban && ban.isActiveAt(now)) {
            BanScreen.of(ban, now).kick(sanctions, notifier, ref);
            repository.seen(ref).map(SeenRecord::player).ifPresent(named -> kickVariants(named, ban, now));
        }
    }

    public void onBanned(ModerationEvent event) {
        Objects.requireNonNull(event, "event");
        Instant now = clock.instant();
        if (event instanceof PlayerTempbanned banned && banned.ban().isActiveAt(now)) {
            kickVariants(banned.target(), banned.ban(), now);
        }
    }

    private void kickVariants(PlayerRef banned, TempbanState.Active ban, Instant now) {
        List<PlayerRef> reached = caseVariants.reachedBy(banned, ban.issuedAt());
        for (PlayerRef variant : reached) {
            BanScreen.of(ban, now).kick(sanctions, notifier, variant);
        }
    }
}
