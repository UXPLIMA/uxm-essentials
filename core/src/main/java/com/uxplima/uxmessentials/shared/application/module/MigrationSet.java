package com.uxplima.uxmessentials.shared.application.module;

import java.util.Objects;

public record MigrationSet(String location) {

    public MigrationSet {
        Objects.requireNonNull(location, "location");
        if (location.isBlank()) {
            throw new IllegalArgumentException("migration location must not be blank");
        }
    }
}
