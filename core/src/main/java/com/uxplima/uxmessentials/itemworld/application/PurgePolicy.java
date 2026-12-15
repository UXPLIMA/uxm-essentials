package com.uxplima.uxmessentials.itemworld.application;

import java.util.Objects;

import com.uxplima.uxmessentials.itemworld.domain.ItemWorldError;
import com.uxplima.uxmessentials.itemworld.domain.PurgeSelection;
import com.uxplima.uxmessentials.shared.domain.Result;

public final class PurgePolicy {

    private final ItemworldConfig config;

    public PurgePolicy(ItemworldConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public PurgeSelection butcher(int radius) {
        return PurgeSelection.butcher(radius, config.purgeMaxRadius());
    }

    public PurgeSelection killAll(String type) {
        return PurgeSelection.killAll(type);
    }

    public Result<PurgeSelection, ItemWorldError> remove(String type, int radius) {
        if (type == null || type.isBlank()) {
            return Result.err(ItemWorldError.UNKNOWN_MOB);
        }
        return Result.ok(PurgeSelection.remove(type, radius, config.purgeMaxRadius()));
    }
}
