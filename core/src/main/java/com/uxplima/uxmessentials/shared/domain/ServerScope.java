package com.uxplima.uxmessentials.shared.domain;

import java.util.Objects;
import java.util.regex.Pattern;

public record ServerScope(String value) {

    private static final Pattern SHAPE = Pattern.compile("(server|set):[A-Za-z0-9_.-]{1,64}");

    public ServerScope {
        Objects.requireNonNull(value, "value");
        if (!SHAPE.matcher(value).matches()) {
            throw new IllegalArgumentException("not a scope: " + value);
        }
    }

    public static boolean isScope(String value) {
        return SHAPE.matcher(Objects.requireNonNull(value, "value")).matches();
    }

    public static ServerScope server(String serverId) {
        return new ServerScope("server:" + serverId);
    }

    public static ServerScope set(String name) {
        return new ServerScope("set:" + name);
    }

    public boolean shared() {
        return value.startsWith("set:");
    }

    public String name() {
        return value.substring(value.indexOf(':') + 1);
    }

    @Override
    public String toString() {
        return value;
    }
}
