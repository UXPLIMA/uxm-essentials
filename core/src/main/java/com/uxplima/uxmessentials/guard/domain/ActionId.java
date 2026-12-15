package com.uxplima.uxmessentials.guard.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record ActionId(String value) implements Comparable<ActionId> {

    private static final Pattern SHAPE = Pattern.compile("[a-z0-9][a-z0-9-]*(\\.[a-z0-9][a-z0-9-]*)*");

    public static final int MAX_LENGTH = 96;

    public ActionId {
        Objects.requireNonNull(value, "value");
        if (value.length() > MAX_LENGTH || !SHAPE.matcher(value).matches()) {
            throw new IllegalArgumentException("not an action id: " + value);
        }
    }

    public static ActionId of(String raw) {
        Objects.requireNonNull(raw, "raw");
        return new ActionId(raw.strip().toLowerCase(Locale.ROOT));
    }

    public @org.jspecify.annotations.Nullable ActionId parent() {
        int dot = value.lastIndexOf('.');
        return dot < 0 ? null : new ActionId(value.substring(0, dot));
    }

    public boolean isWithin(ActionId other) {
        return value.equals(other.value) || value.startsWith(other.value + ".");
    }

    public boolean isWorldAction() {
        return value.equals("world") || value.startsWith("world.");
    }

    @Override
    public int compareTo(ActionId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value;
    }
}
