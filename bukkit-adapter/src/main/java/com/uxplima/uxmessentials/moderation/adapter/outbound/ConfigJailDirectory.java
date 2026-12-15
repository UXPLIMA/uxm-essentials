package com.uxplima.uxmessentials.moderation.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.moderation.adapter.ModerationSettings;
import com.uxplima.uxmessentials.moderation.application.port.JailDirectory;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ConfigJailDirectory implements JailDirectory {

    private final ModerationSettings settings;

    public ConfigJailDirectory(ModerationSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @Override
    public boolean exists(String jail) {
        Objects.requireNonNull(jail, "jail");
        return settings.hasJail(jail);
    }

    @Override
    public boolean isWallClock(String jail) {
        Objects.requireNonNull(jail, "jail");
        return settings.isWallClock(jail);
    }

    @Override
    public java.util.List<String> names() {
        return settings.jailNames().stream().sorted().toList();
    }
}
