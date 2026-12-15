package com.uxplima.uxmessentials.migration.convert.olzie.parse;

import org.jspecify.annotations.Nullable;

public record OlzieRatingRow(long warpId, @Nullable String reviewerUuid, int rate) {}
