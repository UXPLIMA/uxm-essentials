package com.uxplima.uxmessentials.presence.domain;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public final class ActivityPolicy {

    private final Set<ActivityKind> ignored;

    private ActivityPolicy(Set<ActivityKind> ignored) {
        this.ignored = EnumSet.copyOf(Objects.requireNonNull(ignored, "ignored"));
        this.ignored.remove(ActivityKind.MOVE);
    }

    public static ActivityPolicy ignoring(Set<ActivityKind> ignored) {
        return new ActivityPolicy(ignored);
    }

    public static ActivityPolicy countingEverything() {
        return new ActivityPolicy(EnumSet.noneOf(ActivityKind.class));
    }

    public boolean countsAsActivity(ActivityKind kind) {
        Objects.requireNonNull(kind, "kind");
        return !ignored.contains(kind);
    }

    public boolean isIgnored(ActivityKind kind) {
        Objects.requireNonNull(kind, "kind");
        return ignored.contains(kind);
    }
}
