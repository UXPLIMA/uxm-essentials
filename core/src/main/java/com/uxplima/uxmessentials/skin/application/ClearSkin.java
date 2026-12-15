package com.uxplima.uxmessentials.skin.application;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.skin.application.port.SkinRepository;
import com.uxplima.uxmessentials.skin.application.port.SkinView;
import com.uxplima.uxmessentials.skin.domain.event.SkinCleared;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ClearSkin {

    private final SkinRepository repository;
    private final DressLogin dressLogin;
    private final SkinView view;
    private final DomainEventPublisher events;
    private final Clock clock;

    public ClearSkin(
            SkinRepository repository, DressLogin dressLogin, SkinView view, DomainEventPublisher events, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.dressLogin = Objects.requireNonNull(dressLogin, "dressLogin");
        this.view = Objects.requireNonNull(view, "view");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Outcome clear(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        if (repository.find(target.uuid()).isEmpty()) {
            return Outcome.NOTHING_TO_CLEAR;
        }
        repository.delete(target.uuid());
        events.publish(new SkinCleared(target, clock.instant()));
        dressLogin
                .resolve(target.uuid(), target.name())
                .ifPresent(dressed -> view.apply(target, dressed.texture(), dressed.model()));
        return Outcome.CLEARED;
    }

    public enum Outcome {
        CLEARED,
        NOTHING_TO_CLEAR
    }
}
