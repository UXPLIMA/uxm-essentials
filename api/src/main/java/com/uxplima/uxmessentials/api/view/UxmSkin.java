package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.Objects;

public record UxmSkin(String sourceType, String sourceValue, boolean slim, Instant appliedAt) {

    public UxmSkin {
        Objects.requireNonNull(sourceType, "sourceType");
        Objects.requireNonNull(sourceValue, "sourceValue");
        Objects.requireNonNull(appliedAt, "appliedAt");
    }
}
