package com.uxplima.uxmessentials.migration.convert.olzie.parse;

import org.jspecify.annotations.Nullable;

public record OlzieBanRow(
        long warpId,
        @Nullable String playerUuid,
        long time,
        @Nullable String reason) {}
