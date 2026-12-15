package com.uxplima.uxmessentials.itemworld.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.itemworld.domain.ItemWorldError;
import com.uxplima.uxmessentials.itemworld.domain.PowertoolBinding;
import com.uxplima.uxmessentials.shared.domain.Result;

public final class PowertoolPolicy {

    public Result<PowertoolBinding, ItemWorldError> bind(Optional<String> heldItemKey, String rawCommand) {
        Objects.requireNonNull(heldItemKey, "heldItemKey");
        if (heldItemKey.isEmpty() || heldItemKey.get().isBlank()) {
            return Result.err(ItemWorldError.NO_ITEM_IN_HAND);
        }
        String itemKey = heldItemKey.get();
        if (rawCommand == null || rawCommand.isBlank()) {
            return Result.ok(PowertoolBinding.cleared(itemKey));
        }
        return Result.ok(PowertoolBinding.single(itemKey, rawCommand));
    }
}
