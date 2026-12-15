package com.uxplima.uxmessentials.nametags.domain;

import java.util.Objects;
import java.util.OptionalDouble;

import com.uxplima.uxmessentials.shared.display.DisplayCondition;

public record NametagVisibility(
        DisplayCondition showWhen, boolean hideWhileSneaking, boolean respectVanish, OptionalDouble viewerDistance) {

    public NametagVisibility {
        Objects.requireNonNull(showWhen, "showWhen");
        Objects.requireNonNull(viewerDistance, "viewerDistance");
        if (viewerDistance.isPresent()) {
            double blocks = viewerDistance.getAsDouble();
            if (!Double.isFinite(blocks) || blocks < 0) {
                throw new IllegalArgumentException(
                        "viewerDistance must be a finite non-negative block radius: " + blocks);
            }
        }
    }

    public static NametagVisibility alwaysVisible() {
        return new NametagVisibility(DisplayCondition.always(), false, true, OptionalDouble.empty());
    }
}
