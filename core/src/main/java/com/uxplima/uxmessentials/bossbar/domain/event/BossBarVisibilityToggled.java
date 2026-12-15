package com.uxplima.uxmessentials.bossbar.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record BossBarVisibilityToggled(PlayerRef who, boolean hidden) implements BossBarEvent {

    public BossBarVisibilityToggled {
        Objects.requireNonNull(who, "who");
    }
}
