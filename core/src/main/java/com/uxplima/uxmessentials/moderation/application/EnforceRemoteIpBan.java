package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.shared.application.message.Notifier;

public final class EnforceRemoteIpBan {

    private final ModerationRepository repository;
    private final Sanctions sanctions;
    private final ModerationGuard guard;
    private final Notifier notifier;
    private final Clock clock;

    public EnforceRemoteIpBan(
            ModerationRepository repository,
            Sanctions sanctions,
            ModerationGuard guard,
            Notifier notifier,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
        this.guard = Objects.requireNonNull(guard, "guard");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void onRemoteIpBan(String ip) {
        Objects.requireNonNull(ip, "ip");
        repository
                .activeIpBan(ip, clock.instant())
                .ifPresent(ban -> IpBanKick.kickEveryoneOn(ban, Optional.empty(), guard, sanctions, notifier));
    }
}
