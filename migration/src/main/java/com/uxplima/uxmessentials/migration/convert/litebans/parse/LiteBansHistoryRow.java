package com.uxplima.uxmessentials.migration.convert.litebans.parse;

import java.time.Instant;
import java.util.Objects;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record LiteBansHistoryRow(String uuid, @Nullable String name, Instant date) {

    public LiteBansHistoryRow {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(date, "date");
    }
}
