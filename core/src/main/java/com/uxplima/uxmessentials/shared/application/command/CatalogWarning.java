package com.uxplima.uxmessentials.shared.application.command;

import java.util.Objects;

public record CatalogWarning(String message) {

    public CatalogWarning {
        Objects.requireNonNull(message, "message");
    }
}
