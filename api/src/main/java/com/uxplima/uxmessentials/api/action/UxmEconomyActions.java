package com.uxplima.uxmessentials.api.action;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmMoney;

public interface UxmEconomyActions {

    CompletableFuture<UxmResult<UxmMoney>> deposit(UUID playerId, BigDecimal amount);

    CompletableFuture<UxmResult<UxmMoney>> deposit(UUID playerId, BigDecimal amount, String currency);

    CompletableFuture<UxmResult<UxmMoney>> withdraw(UUID playerId, BigDecimal amount);

    CompletableFuture<UxmResult<UxmMoney>> withdraw(UUID playerId, BigDecimal amount, String currency);

    CompletableFuture<UxmResult<UxmMoney>> set(UUID playerId, BigDecimal amount);

    CompletableFuture<UxmResult<UxmMoney>> set(UUID playerId, BigDecimal amount, String currency);

    CompletableFuture<UxmOutcome> transfer(UUID fromId, UUID toId, BigDecimal amount);

    CompletableFuture<UxmOutcome> transfer(UUID fromId, UUID toId, BigDecimal amount, String currency);
}
