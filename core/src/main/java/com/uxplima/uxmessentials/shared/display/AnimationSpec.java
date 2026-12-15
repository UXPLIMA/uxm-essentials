package com.uxplima.uxmessentials.shared.display;

import java.util.List;
import java.util.Objects;

public record AnimationSpec(String name, AnimationType type, List<String> frames, int intervalTicks) {

    public enum AnimationType {
        FRAMES,
        SCROLL,
        GRADIENT
    }

    public AnimationSpec {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(frames, "frames");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        frames = List.copyOf(frames);
        if (frames.isEmpty()) {
            throw new IllegalArgumentException("frames must not be empty");
        }
        if (intervalTicks < 1) {
            throw new IllegalArgumentException("intervalTicks must be >= 1: " + intervalTicks);
        }
    }

    public String frameAt(long tick) {
        if (tick < 0) {
            throw new IllegalArgumentException("tick must be >= 0: " + tick);
        }
        return switch (type) {
            case FRAMES -> frames.get((int) ((tick / intervalTicks) % frames.size()));
            case SCROLL, GRADIENT -> frames.get(0);
        };
    }
}
