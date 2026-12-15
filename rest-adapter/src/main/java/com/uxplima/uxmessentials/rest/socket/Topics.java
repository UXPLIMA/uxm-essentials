package com.uxplima.uxmessentials.rest.socket;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

public final class Topics {

    private static final String EVERYTHING = "*";

    private final Set<String> patterns = new CopyOnWriteArraySet<>();

    public void add(Collection<String> wanted) {
        wanted.stream().map(Topics::clean).filter(pattern -> !pattern.isEmpty()).forEach(patterns::add);
    }

    public void remove(Collection<String> unwanted) {
        unwanted.stream().map(Topics::clean).forEach(patterns::remove);
    }

    public Set<String> current() {
        return Set.copyOf(patterns);
    }

    public boolean wants(String eventName) {
        Objects.requireNonNull(eventName, "eventName");
        for (String pattern : patterns) {
            if (matches(pattern, eventName)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matches(String pattern, String eventName) {
        if (EVERYTHING.equals(pattern)) {
            return true;
        }
        if (pattern.endsWith(EVERYTHING)) {
            return eventName.startsWith(pattern.substring(0, pattern.length() - 1));
        }
        return pattern.equals(eventName);
    }

    private static String clean(String raw) {
        return raw == null ? "" : raw.trim();
    }
}
