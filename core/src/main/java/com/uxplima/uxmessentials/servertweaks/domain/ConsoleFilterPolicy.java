package com.uxplima.uxmessentials.servertweaks.domain;

import java.util.List;
import java.util.Objects;

public final class ConsoleFilterPolicy {

    private final boolean enabled;
    private final List<String> patterns;

    public ConsoleFilterPolicy(boolean enabled, List<String> patterns) {
        this.enabled = enabled;
        this.patterns = List.copyOf(Objects.requireNonNull(patterns, "patterns"));
    }

    public boolean shouldSuppress(String line) {
        Objects.requireNonNull(line, "line");
        if (!enabled || patterns.isEmpty()) {
            return false;
        }
        for (String pattern : patterns) {
            if (!pattern.isEmpty() && line.contains(pattern)) {
                return true;
            }
        }
        return false;
    }
}
