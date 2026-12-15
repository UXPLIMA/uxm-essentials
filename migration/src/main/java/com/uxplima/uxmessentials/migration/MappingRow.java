package com.uxplima.uxmessentials.migration;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record MappingRow(String sourceField, String target, String context, String mapper, String conflictUnit) {

    public MappingRow {
        Objects.requireNonNull(sourceField, "sourceField");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(mapper, "mapper");
        Objects.requireNonNull(conflictUnit, "conflictUnit");
    }
}
