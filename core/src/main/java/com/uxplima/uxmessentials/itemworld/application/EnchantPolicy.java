package com.uxplima.uxmessentials.itemworld.application;

import java.util.Objects;

import com.uxplima.uxmessentials.itemworld.domain.EnchantSpec;
import com.uxplima.uxmessentials.itemworld.domain.ItemWorldError;
import com.uxplima.uxmessentials.shared.domain.Result;

public final class EnchantPolicy {

    private final ItemworldConfig config;

    public EnchantPolicy(ItemworldConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public Result<EnchantSpec, ItemWorldError> validate(String rawEnchant, int requestedLevel) {
        return EnchantSpec.of(rawEnchant, requestedLevel, config.maxEnchantLevel())
                .<Result<EnchantSpec, ItemWorldError>>map(Result::ok)
                .orElseGet(() -> Result.err(ItemWorldError.UNKNOWN_ENCHANT));
    }
}
