package com.uxplima.uxmessentials.nametags.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public record NametagAppearance(
        String billboard,
        boolean seeThrough,
        Optional<String> backgroundColor,
        OptionalInt backgroundOpacity,
        boolean textShadow,
        Optional<String> glowColor,
        OptionalInt lineWidth,
        OptionalDouble viewRange,
        double scale,
        double yOffset,
        boolean hideThroughBlocks,
        OptionalInt obscuredOpacity) {

    public NametagAppearance {
        Objects.requireNonNull(billboard, "billboard");
        Objects.requireNonNull(backgroundColor, "backgroundColor");
        Objects.requireNonNull(backgroundOpacity, "backgroundOpacity");
        Objects.requireNonNull(glowColor, "glowColor");
        Objects.requireNonNull(lineWidth, "lineWidth");
        Objects.requireNonNull(viewRange, "viewRange");
        Objects.requireNonNull(obscuredOpacity, "obscuredOpacity");
        if (scale <= 0) {
            throw new IllegalArgumentException("scale must be > 0: " + scale);
        }
        if (backgroundOpacity.isPresent()) {
            int opacity = backgroundOpacity.getAsInt();
            if (opacity < 0 || opacity > 255) {
                throw new IllegalArgumentException("backgroundOpacity must be 0..255: " + opacity);
            }
        }
        if (obscuredOpacity.isPresent()) {
            int opacity = obscuredOpacity.getAsInt();
            if (opacity < 0 || opacity > 255) {
                throw new IllegalArgumentException("obscuredOpacity must be 0..255: " + opacity);
            }
        }
        if (!Double.isFinite(yOffset)) {
            throw new IllegalArgumentException("yOffset must be finite: " + yOffset);
        }
    }

    public static NametagAppearance defaults() {
        return new NametagAppearance(
                "CENTER",
                false,
                Optional.empty(),
                OptionalInt.empty(),
                false,
                Optional.empty(),
                OptionalInt.empty(),
                OptionalDouble.empty(),
                1.0,
                0.3,
                false,
                OptionalInt.empty());
    }
}
