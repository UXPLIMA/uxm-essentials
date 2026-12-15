package com.uxplima.uxmessentials.communication.domain;

import java.util.List;
import java.util.Objects;

public record InfoPage(String command, List<String> lines, int pageSize) {

    public static final int DEFAULT_PAGE_SIZE = 8;

    public static final int MAX_PAGE_SIZE = 100;

    public InfoPage {
        Objects.requireNonNull(command, "command");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
        String normalised = command.toLowerCase(java.util.Locale.ROOT);
        if (!normalised.matches("[a-z][a-z0-9_-]*")) {
            throw new IllegalArgumentException("info page command must be a single bare word: " + command);
        }
        command = normalised;
        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("info page size must be in 1.." + MAX_PAGE_SIZE + ": " + pageSize);
        }
    }

    public static InfoPage of(String command, List<String> lines) {
        return new InfoPage(command, lines, DEFAULT_PAGE_SIZE);
    }

    public static InfoPage of(String command, List<String> lines, int pageSize) {
        return new InfoPage(command, lines, pageSize);
    }

    public int size() {
        return lines.size();
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    public int pageCount() {
        if (lines.isEmpty()) {
            return 1;
        }
        return (lines.size() + pageSize - 1) / pageSize;
    }
}
