package com.uxplima.uxmessentials.scoreboard.application;

import java.util.Objects;

import com.uxplima.uxmessentials.scoreboard.application.port.ScoreboardVisibilityStore;
import com.uxplima.uxmessentials.scoreboard.domain.ScoreboardMessageKey;
import com.uxplima.uxmessentials.scoreboard.domain.event.ScoreboardVisibilityToggled;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ToggleScoreboard {

    private final ScoreboardVisibilityStore store;
    private final Notifier notifier;
    private final DomainEventPublisher events;

    public ToggleScoreboard(ScoreboardVisibilityStore store, Notifier notifier, DomainEventPublisher events) {
        this.store = Objects.requireNonNull(store, "store");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
    }

    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        boolean hidden = store.toggle(who);
        notifier.send(who, hidden ? ScoreboardMessageKey.SCOREBOARD_HIDDEN : ScoreboardMessageKey.SCOREBOARD_SHOWN);
        events.publish(new ScoreboardVisibilityToggled(who, hidden));
        return hidden;
    }
}
