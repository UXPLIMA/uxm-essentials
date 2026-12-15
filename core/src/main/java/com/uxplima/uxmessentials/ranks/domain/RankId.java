package com.uxplima.uxmessentials.ranks.domain;

import java.util.Objects;

public record RankId(String value) {

    public RankId {
        Objects.requireNonNull(value, "value");
        value = value.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("rank id must not be blank");
        }
    }

    public static RankId of(String value) {
        return new RankId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
