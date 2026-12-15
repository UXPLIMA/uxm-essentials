package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Optional;
import java.util.OptionalInt;

import com.uxplima.uxmessentials.economy.application.port.BaltopRow;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface EconomyPlaceholders {

    Money balance(PlayerRef who);

    String formatted(PlayerRef who);

    String compact(PlayerRef who);

    OptionalInt baltopPosition(PlayerRef who);

    Optional<Currency> currency(String currencyId);

    Currency defaultCurrency();

    Money balance(PlayerRef who, Currency currency);

    Optional<BaltopRow> baltopRow(Currency currency, int rank);
}
