package com.uxplima.uxmessentials.scoreboard.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record ScoreboardVisibilityToggled(PlayerRef who, boolean hidden) implements ScoreboardEvent {

    public ScoreboardVisibilityToggled {
        Objects.requireNonNull(who, "who");
    }
}
