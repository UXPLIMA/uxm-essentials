package com.uxplima.uxmessentials.api.view;

import java.util.Objects;

public record UxmRank(String id, String displayName, int order, long cost) {

    public UxmRank {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayName, "displayName");
        if (cost < 0L) {
            throw new IllegalArgumentException("a rank cost is never negative: " + cost);
        }
    }
}
