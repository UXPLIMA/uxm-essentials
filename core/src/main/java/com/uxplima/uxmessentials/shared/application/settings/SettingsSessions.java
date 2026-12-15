package com.uxplima.uxmessentials.shared.application.settings;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;

public final class SettingsSessions {

    private final HeldSettings settings;
    private final Scheduler scheduler;

    public SettingsSessions(HeldSettings settings, Scheduler scheduler) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public void loggingIn(UUID player) {
        settings.load(Objects.requireNonNull(player, "player"));
    }

    public void joined(UUID player) {
        Objects.requireNonNull(player, "player");
        if (!settings.holds(player)) {
            scheduler.async(() -> settings.load(player));
        }
    }

    public void quit(UUID player) {
        settings.forget(Objects.requireNonNull(player, "player"));
    }

    public void closed(UUID player, boolean onlineNow) {
        if (!onlineNow) {
            settings.forget(Objects.requireNonNull(player, "player"));
        }
    }

    public void adopt(UUID player) {
        Objects.requireNonNull(player, "player");
        scheduler.async(() -> settings.load(player));
    }
}
