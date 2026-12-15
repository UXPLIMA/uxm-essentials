package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public enum ListDisplayMode {
    GUI,
    CHAT;

    public static final String CONFIG_KEY = "list-display";

    public static ListDisplayMode from(ConfigStore config) {
        return from(config, CONFIG_KEY);
    }

    public static ListDisplayMode from(ConfigStore config, String key) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(key, "key");
        String raw = config.getString(key, "gui").trim().toLowerCase(Locale.ROOT);
        return "chat".equals(raw) ? CHAT : GUI;
    }
}
