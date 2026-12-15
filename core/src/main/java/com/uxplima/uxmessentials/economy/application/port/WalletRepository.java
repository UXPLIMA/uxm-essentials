package com.uxplima.uxmessentials.economy.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.economy.domain.Wallet;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public interface WalletRepository {

    Optional<Wallet> findByOwner(PlayerRef owner);

    Wallet ensureOwner(PlayerRef owner);

    void upsertBalance(PlayerRef owner, Money balance);

    Result<Unit, TransferError> transfer(PlayerRef from, PlayerRef to, Money amount);

    Result<Unit, TransferError> debit(PlayerRef owner, Money amount);

    Result<Unit, TransferError> credit(PlayerRef owner, Money amount);

    Result<Unit, TransferError> exchange(PlayerRef owner, Money debit, Money credit);

    List<BaltopRow> top(Currency currency, int limit);
}
