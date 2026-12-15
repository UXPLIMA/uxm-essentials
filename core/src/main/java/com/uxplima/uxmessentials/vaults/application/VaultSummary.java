package com.uxplima.uxmessentials.vaults.application;

import org.jspecify.annotations.Nullable;

public record VaultSummary(
        int index, @Nullable String displayName, @Nullable String iconMaterial) {

    public VaultSummary {
        if (index < 1) {
            throw new IllegalArgumentException("vault index must be at least 1: " + index);
        }
    }
}
