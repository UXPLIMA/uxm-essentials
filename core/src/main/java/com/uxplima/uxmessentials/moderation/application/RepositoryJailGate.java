package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.util.Objects;
import java.util.function.Predicate;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.port.JailGate;

public final class RepositoryJailGate implements JailGate {

    private final ModerationRepository repository;
    private final Clock clock;
    private final Predicate<PlayerRef> frozen;

    public RepositoryJailGate(ModerationRepository repository, Clock clock) {
        this(repository, clock, who -> false);
    }

    public RepositoryJailGate(ModerationRepository repository, Clock clock, Predicate<PlayerRef> frozen) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.frozen = Objects.requireNonNull(frozen, "frozen");
    }

    @Override
    public boolean isJailed(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return repository.loadJail(who).isActiveAt(clock.instant());
    }

    @Override
    public boolean isFrozen(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return frozen.test(who);
    }
}
