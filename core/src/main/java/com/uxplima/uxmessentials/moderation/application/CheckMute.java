package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class CheckMute {

    private final ModerationRepository repository;
    private final Notifier notifier;
    private final Clock clock;

    public CheckMute(ModerationRepository repository, Notifier notifier, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void show(PlayerRef viewer, PlayerRef target) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        MuteState mute = repository.loadMute(target);
        Instant now = clock.instant();
        if (!mute.isActiveAt(now)) {
            notifier.send(viewer, ModerationMessageKey.MOD_CHECK_NOT_MUTED, Map.of("player", target.name()));
            return;
        }
        notifier.send(viewer, ModerationMessageKey.MOD_CHECK_MUTED, active(viewer, target, mute));
    }

    private Map<String, String> active(PlayerRef viewer, PlayerRef target, MuteState mute) {
        Issuer issuer = issuerOf(mute);
        return Map.of(
                "player", target.name(),
                "actor", issuer.name(),
                "reason", reasonOf(viewer, mute),
                "expiry", mute.expiry().map(Object::toString).orElse(""));
    }

    private static Issuer issuerOf(MuteState mute) {
        return switch (mute) {
            case MuteState.Permanent permanent -> permanent.issuer();
            case MuteState.Timed timed -> timed.issuer();
            case MuteState.None none -> throw new IllegalStateException("an inactive mute has no issuer");
        };
    }

    private String reasonOf(PlayerRef viewer, MuteState mute) {
        return switch (mute) {
            case MuteState.Permanent permanent ->
                SanctionReasons.shown(notifier::render, viewer, permanent.reason(), permanent.drawnReason());
            case MuteState.Timed timed ->
                SanctionReasons.shown(notifier::render, viewer, timed.reason(), timed.drawnReason());
            case MuteState.None none -> "";
        };
    }
}
