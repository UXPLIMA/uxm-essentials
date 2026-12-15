package com.uxplima.uxmessentials.playerstate.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.PlaytimeRepository;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ResetPlaytime {

    private final PlaytimeRepository repository;
    private final Notifier notifier;

    public ResetPlaytime(PlaytimeRepository repository, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void reset(PlayerRef who) {
        resetFor(who, who);
    }

    public void resetFor(PlayerRef actor, PlayerRef subject) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(subject, "subject");
        repository.reset(subject.uuid());
        PlayerstateMessageKey key = actor.equals(subject)
                ? PlayerstateMessageKey.PLAYTIME_RESET
                : PlayerstateMessageKey.PLAYTIME_RESET_OTHER;
        notifier.send(actor, key, Map.of("player", subject.name()));
    }

    public void resetAll(PlayerRef actor) {
        Objects.requireNonNull(actor, "actor");
        repository.resetAll();
        notifier.send(actor, PlayerstateMessageKey.PLAYTIME_RESET_ALL);
    }
}
