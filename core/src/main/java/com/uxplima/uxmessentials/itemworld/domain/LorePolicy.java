package com.uxplima.uxmessentials.itemworld.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class LorePolicy {

    private LorePolicy() {}

    public static List<String> add(List<String> lore, String line) {
        Objects.requireNonNull(lore, "lore");
        Objects.requireNonNull(line, "line");
        List<String> next = new ArrayList<>(lore);
        next.add(line);
        return List.copyOf(next);
    }

    public static List<String> clear() {
        return List.of();
    }

    public static Optional<List<String>> set(List<String> lore, int lineNumber, String line) {
        Objects.requireNonNull(lore, "lore");
        Objects.requireNonNull(line, "line");
        if (lineNumber < 1 || lineNumber > lore.size()) {
            return Optional.empty();
        }
        List<String> next = new ArrayList<>(lore);
        next.set(lineNumber - 1, line);
        return Optional.of(List.copyOf(next));
    }

    public static Optional<List<String>> insert(List<String> lore, int lineNumber, String line) {
        Objects.requireNonNull(lore, "lore");
        Objects.requireNonNull(line, "line");
        if (lineNumber < 1 || lineNumber > lore.size() + 1) {
            return Optional.empty();
        }
        List<String> next = new ArrayList<>(lore);
        next.add(lineNumber - 1, line);
        return Optional.of(List.copyOf(next));
    }

    public static Optional<List<String>> remove(List<String> lore, int lineNumber) {
        Objects.requireNonNull(lore, "lore");
        if (lineNumber < 1 || lineNumber > lore.size()) {
            return Optional.empty();
        }
        List<String> next = new ArrayList<>(lore);
        next.remove(lineNumber - 1);
        return Optional.of(List.copyOf(next));
    }
}
