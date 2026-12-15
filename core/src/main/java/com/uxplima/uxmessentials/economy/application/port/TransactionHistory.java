package com.uxplima.uxmessentials.economy.application.port;

import java.util.List;
import java.util.UUID;

import com.uxplima.uxmessentials.economy.domain.EconomyReason;
import com.uxplima.uxmessentials.economy.domain.Money;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface TransactionHistory {

    List<HistoryRecord> queryTransactions(UUID playerUuid, int limit, int offset);

    List<HistoryRecord> queryGlobalTransactions(int limit, int offset);

    void recordTransfer(String fromId, String toId, Money amount, EconomyReason reason, long at);

    void recordCredit(String ownerId, Money amount, EconomyReason reason, long at);

    void recordDebit(String ownerId, Money amount, EconomyReason reason, long at);

    List<HistoryRecord> queryBankTransactions(String bankId, int limit, int offset);

    void flush();
}
