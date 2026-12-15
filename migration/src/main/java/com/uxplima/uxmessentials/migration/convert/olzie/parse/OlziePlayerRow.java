package com.uxplima.uxmessentials.migration.convert.olzie.parse;

import org.jspecify.annotations.Nullable;

public record OlziePlayerRow(long warpId, @Nullable String playerUuid) {}
