package com.uxplima.uxmessentials.economy.application.port;

import java.util.List;
import java.util.Set;

import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.economy.domain.TransferResult;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public interface EconomyProvider {

    boolean hasAccount(PlayerRef owner, Currency currency);

    void ensureAccount(PlayerRef owner, Currency currency);

    Money balance(PlayerRef owner, Currency currency);

    Result<Unit, TransferError> credit(PlayerRef owner, Money amount);

    Result<Unit, TransferError> debit(PlayerRef owner, Money amount);

    TransferResult transfer(PlayerRef from, PlayerRef to, Money amount);

    List<BaltopRow> top(Currency currency, int limit);

    Set<Currency> currencies();
}
