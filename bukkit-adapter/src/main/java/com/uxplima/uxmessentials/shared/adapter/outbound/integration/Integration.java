package com.uxplima.uxmessentials.shared.adapter.outbound.integration;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record Integration(String plugin, IntegrationFamily family, String seam, String purpose) {

    public Integration {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(family, "family");
        Objects.requireNonNull(seam, "seam");
        Objects.requireNonNull(purpose, "purpose");
    }
}
