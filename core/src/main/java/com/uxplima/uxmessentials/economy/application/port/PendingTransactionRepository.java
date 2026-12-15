package com.uxplima.uxmessentials.economy.application.port;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PendingTransactionRepository {

    void queueCredit(PlayerRef player, String currencyId, BigDecimal amount);

    default List<PendingTransaction> getAndClearPending(UUID playerUuid) {
        return getAndClearPending(playerUuid, Set.of());
    }

    List<PendingTransaction> getAndClearPending(UUID playerUuid, Set<String> leave);

    record PendingTransaction(String id, UUID playerUuid, String currencyId, BigDecimal amount) {}
}
