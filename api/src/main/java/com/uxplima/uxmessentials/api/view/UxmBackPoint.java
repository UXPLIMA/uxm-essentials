package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.Objects;

public record UxmBackPoint(UxmLocation location, UxmBackCause cause, Instant capturedAt) {

    public UxmBackPoint {
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(cause, "cause");
        Objects.requireNonNull(capturedAt, "capturedAt");
    }
}
