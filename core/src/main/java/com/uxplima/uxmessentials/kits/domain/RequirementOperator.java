package com.uxplima.uxmessentials.kits.domain;

import java.util.Objects;
import java.util.Optional;

public enum RequirementOperator {
    EQ("=="),

    NEQ("!="),

    GTE(">="),

    LTE("<="),

    GT(">"),

    LT("<");

    private final String token;

    RequirementOperator(String token) {
        this.token = token;
    }

    public String token() {
        return token;
    }

    public boolean isOrdered() {
        return this == GTE || this == LTE || this == GT || this == LT;
    }

    public static Optional<RequirementOperator> parse(String raw) {
        Objects.requireNonNull(raw, "raw");
        String token = raw.strip();
        for (RequirementOperator op : values()) {
            if (op.token.equals(token)) {
                return Optional.of(op);
            }
        }
        return Optional.empty();
    }
}
