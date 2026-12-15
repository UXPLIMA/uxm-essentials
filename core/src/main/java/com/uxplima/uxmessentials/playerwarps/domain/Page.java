package com.uxplima.uxmessentials.playerwarps.domain;

import java.util.List;
import java.util.Objects;

public record Page<T>(List<T> items, long totalCount, int page, int pageSize) {

    public Page {
        Objects.requireNonNull(items, "items");
        items = List.copyOf(items);
        if (totalCount < 0) {
            throw new IllegalArgumentException("totalCount must not be negative: " + totalCount);
        }
        if (page < 0) {
            throw new IllegalArgumentException("page must not be negative: " + page);
        }
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize must be at least 1: " + pageSize);
        }
    }

    public static <T> Page<T> empty(int page, int pageSize) {
        return new Page<>(List.of(), 0L, page, pageSize);
    }

    public boolean hasNext() {
        return (long) (page + 1) * pageSize < totalCount;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }
}
