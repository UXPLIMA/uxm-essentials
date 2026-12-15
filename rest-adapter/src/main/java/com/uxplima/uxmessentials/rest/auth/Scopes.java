package com.uxplima.uxmessentials.rest.auth;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

public final class Scopes {

    public static final String READ = "read";

    public static final String WRITE = "write";

    public static final String EVENTS = "events";

    public static final Set<String> ALL = Set.of(READ, WRITE, EVENTS);

    private Scopes() {}

    public static Set<String> parse(String raw) {
        Set<String> parsed = new TreeSet<>();
        for (String part : raw.split(",", -1)) {
            String scope = part.trim().toLowerCase(Locale.ROOT);
            if (ALL.contains(scope)) {
                parsed.add(scope);
            }
        }
        if (parsed.isEmpty()) {
            throw new IllegalArgumentException("no scope in that list: " + raw);
        }
        return Set.copyOf(parsed);
    }
}
