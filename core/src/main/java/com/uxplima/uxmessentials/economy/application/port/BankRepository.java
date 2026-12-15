package com.uxplima.uxmessentials.economy.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.economy.domain.BankError;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.SharedBank;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public interface BankRepository {

    Optional<SharedBank> findById(String id);

    void save(SharedBank bank);

    void delete(String id);

    List<String> findBankIdsForPlayer(UUID uuid);

    List<SharedBank> findAll();

    void creditBank(String bankId, Money interest);

    Result<Unit, BankError> deposit(String bankId, PlayerRef player, Money amount);

    Result<Unit, BankError> withdraw(String bankId, PlayerRef player, Money amount);
}
