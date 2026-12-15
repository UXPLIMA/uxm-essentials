package com.uxplima.uxmessentials.teleport.domain;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public record BackCapturePolicy(Set<TeleportCauseCategory> ignoredCauses) {

    public BackCapturePolicy {
        Objects.requireNonNull(ignoredCauses, "ignoredCauses");
        ignoredCauses = Set.copyOf(ignoredCauses);
    }

    public static BackCapturePolicy defaults() {
        return new BackCapturePolicy(EnumSet.of(TeleportCauseCategory.ENDER_PEARL, TeleportCauseCategory.CHORUS_FRUIT));
    }

    public static BackCapturePolicy captureAll() {
        return new BackCapturePolicy(Set.of());
    }

    public boolean capturesOn(TeleportCauseCategory cause) {
        Objects.requireNonNull(cause, "cause");
        return !ignoredCauses.contains(cause);
    }
}
