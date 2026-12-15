package com.uxplima.uxmessentials.shared.application.hop;

import java.util.Objects;
import java.util.Optional;

public record HopResolution(String label, Optional<HopLanding> landing, boolean withdrawn) {

    public HopResolution {
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(landing, "landing");
        if (withdrawn && landing.isPresent()) {
            throw new IllegalArgumentException("a withdrawn hop has no landing");
        }
    }

    public HopResolution(String label, Optional<HopLanding> landing) {
        this(label, landing, false);
    }

    public static HopResolution landsAt(String label, HopLanding landing) {
        return new HopResolution(label, Optional.of(landing), false);
    }

    public static HopResolution unreachable(String label) {
        return new HopResolution(label, Optional.empty(), false);
    }

    public static HopResolution withdrawn(String label) {
        return new HopResolution(label, Optional.empty(), true);
    }
}
