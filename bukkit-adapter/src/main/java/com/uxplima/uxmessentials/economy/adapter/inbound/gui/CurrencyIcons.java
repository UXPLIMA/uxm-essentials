package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.util.Locale;
import java.util.Objects;

import org.bukkit.Material;

import com.uxplima.uxmessentials.economy.domain.Currency;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class CurrencyIcons {

    private CurrencyIcons() {}

    static Material materialFor(Currency currency, Material fallback) {
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(fallback, "fallback");
        return currency.iconMaterial()
                .map(name -> Material.matchMaterial(name.toUpperCase(Locale.ROOT)))
                .filter(material -> material != null && !material.isAir())
                .orElse(fallback);
    }
}
