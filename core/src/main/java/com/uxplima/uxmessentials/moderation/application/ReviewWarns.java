package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.Warn;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ReviewWarns {

    private final ModerationRepository repository;
    private final Notifier notifier;
    private final Clock clock;

    public ReviewWarns(ModerationRepository repository, Notifier notifier, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void review(PlayerRef actor, PlayerRef target) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        List<Warn> warns = repository.warns(target, clock.instant());
        if (warns.isEmpty()) {
            notifier.send(actor, ModerationMessageKey.WARNS_EMPTY, Map.of("player", target.name()));
            return;
        }
        notifier.send(
                actor,
                ModerationMessageKey.WARNS_HEADER,
                Map.of("player", target.name(), "count", Integer.toString(warns.size())));
        warns.forEach(warn -> notifier.send(actor, ModerationMessageKey.WARNS_ENTRY, entry(actor, warn)));
    }

    private Map<String, String> entry(PlayerRef viewer, Warn warn) {
        return Map.of(
                "issuer", warn.issuer().name(),
                "reason", SanctionReasons.shown(notifier::render, viewer, warn.reason(), Optional.empty()),
                "when", warn.issuedAt().toString());
    }
}
