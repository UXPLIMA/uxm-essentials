package com.uxplima.uxmessentials.shared.adapter.outbound.hud;

import java.util.Locale;
import java.util.Objects;

import net.kyori.adventure.bossbar.BossBar;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record ChannelDisplay(
        int titleFadeInMs,
        int titleStayMs,
        int titleFadeOutMs,
        BossBar.Color bossBarColor,
        BossBar.Overlay bossBarOverlay,
        long bossBarSeconds) {

    public ChannelDisplay {
        Objects.requireNonNull(bossBarColor, "bossBarColor");
        Objects.requireNonNull(bossBarOverlay, "bossBarOverlay");
        if (bossBarSeconds < 1) {
            bossBarSeconds = 1;
        }
    }

    public static BossBar.Color color(String name) {
        try {
            return BossBar.Color.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return BossBar.Color.PURPLE;
        }
    }

    public static BossBar.Overlay overlay(String name) {
        try {
            return BossBar.Overlay.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return BossBar.Overlay.PROGRESS;
        }
    }
}
