package com.uxplima.uxmessentials.api.query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmBaltopEntry;
import com.uxplima.uxmessentials.api.view.UxmMoney;

public interface UxmEconomyQuery {

    List<String> currencies();

    CompletableFuture<UxmMoney> balance(UUID playerId);

    CompletableFuture<Optional<UxmMoney>> balance(UUID playerId, String currency);

    CompletableFuture<List<UxmMoney>> balances(UUID playerId);

    CompletableFuture<Boolean> canAfford(UUID playerId, BigDecimal amount);

    CompletableFuture<Boolean> canAfford(UUID playerId, BigDecimal amount, String currency);

    CompletableFuture<List<UxmBaltopEntry>> top(int limit);

    CompletableFuture<List<UxmBaltopEntry>> top(String currency, int limit);
}
