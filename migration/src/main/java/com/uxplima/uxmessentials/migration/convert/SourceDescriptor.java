package com.uxplima.uxmessentials.migration.convert;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record SourceDescriptor(SourceId sourceId, String displayName, String layout, List<String> surfaces) {

    public SourceDescriptor {
        Objects.requireNonNull(sourceId, "sourceId");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(layout, "layout");
        surfaces = List.copyOf(Objects.requireNonNull(surfaces, "surfaces"));
        if (displayName.isBlank()) {
            throw new IllegalArgumentException("displayName must not be blank");
        }
    }
}
