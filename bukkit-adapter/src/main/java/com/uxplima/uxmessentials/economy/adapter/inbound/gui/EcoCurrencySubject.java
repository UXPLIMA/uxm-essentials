package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import com.uxplima.uxmessentials.economy.domain.Currency;
import org.jspecify.annotations.NullMarked;

@NullMarked
public sealed interface EcoCurrencySubject permits EconomyTargetMenu.TargetSubject, EconomyBulkMenu.BulkSubject {

    Currency active();
}
