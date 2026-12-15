package com.uxplima.uxmessentials.communication.application;

import java.util.List;
import java.util.Objects;

public record InfoPageView(String command, List<String> lines, int page, int pageCount) {

    public InfoPageView {
        Objects.requireNonNull(command, "command");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
        if (page < 1) {
            throw new IllegalArgumentException("page must be >= 1: " + page);
        }
        if (pageCount < 1) {
            throw new IllegalArgumentException("pageCount must be >= 1: " + pageCount);
        }
        if (page > pageCount) {
            throw new IllegalArgumentException("page " + page + " exceeds pageCount " + pageCount);
        }
    }

    public boolean isPaginated() {
        return pageCount > 1;
    }
}
