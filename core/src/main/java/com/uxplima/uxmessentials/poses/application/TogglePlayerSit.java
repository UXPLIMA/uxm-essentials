package com.uxplima.uxmessentials.poses.application;

import java.util.Objects;

import com.uxplima.uxmessentials.poses.application.port.PlayerSitPreferences;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class TogglePlayerSit {

    private final PlayerSitPreferences preferences;

    public TogglePlayerSit(PlayerSitPreferences preferences) {
        this.preferences = Objects.requireNonNull(preferences, "preferences");
    }

    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return preferences.toggle(who);
    }
}
