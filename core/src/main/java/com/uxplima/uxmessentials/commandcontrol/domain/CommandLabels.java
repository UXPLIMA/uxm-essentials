package com.uxplima.uxmessentials.commandcontrol.domain;

import java.util.Locale;
import java.util.Objects;

public final class CommandLabels {

    private CommandLabels() {}

    public static String lowerBaseLabel(String rawMessage) {
        Objects.requireNonNull(rawMessage, "rawMessage");
        if (rawMessage.isBlank()) {
            return rawMessage;
        }
        boolean slash = rawMessage.startsWith("/");
        String body = slash ? rawMessage.substring(1) : rawMessage;
        int space = body.indexOf(' ');
        String label = space < 0 ? body : body.substring(0, space);
        String rest = space < 0 ? "" : body.substring(space);
        String lowered = label.toLowerCase(Locale.ROOT);
        return (slash ? "/" : "") + lowered + rest;
    }
}
