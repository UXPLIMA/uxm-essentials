package com.uxplima.uxmessentials.economy.application.port;

import java.util.List;

import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.Precision;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public interface CurrencyBackend {

    String id();

    boolean available();

    boolean worksOffline();

    boolean atomicDebit();

    Precision precision();

    Money balance(PlayerRef owner, Currency currency);

    Result<Unit, TransferError> credit(PlayerRef owner, Money amount);

    Result<Unit, TransferError> debit(PlayerRef owner, Money amount);

    List<BaltopRow> top(Currency currency, int limit);
}
