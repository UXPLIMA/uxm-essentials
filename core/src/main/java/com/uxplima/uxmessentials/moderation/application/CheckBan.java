package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class CheckBan {

    private final ModerationRepository repository;
    private final Notifier notifier;
    private final Clock clock;

    public CheckBan(ModerationRepository repository, Notifier notifier, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void show(PlayerRef viewer, PlayerRef target) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        if (repository.loadTempban(target) instanceof TempbanState.Active active
                && active.isActiveAt(clock.instant())) {
            notifier.send(
                    viewer,
                    ModerationMessageKey.MOD_CHECK_BANNED,
                    Map.of(
                            "player", target.name(),
                            "actor", active.issuer().name(),
                            "reason",
                                    SanctionReasons.shown(
                                            notifier::render, viewer, active.reason(), active.drawnReason()),
                            "expiry", expiry(viewer, active)));
            return;
        }
        notifier.send(viewer, ModerationMessageKey.MOD_CHECK_NOT_BANNED, Map.of("player", target.name()));
    }

    private String expiry(PlayerRef viewer, TempbanState.Active ban) {
        return Ban.endOf(ban)
                .map(Instant::toString)
                .orElseGet(() -> notifier.fragment(viewer, ModerationMessageKey.MOD_GUI_VALUE_PERMANENT, Map.of()));
    }
}
