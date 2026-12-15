package com.uxplima.uxmessentials.economy.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;

public sealed interface EconomyEvent extends DomainEvent
        permits WalletCredited,
                WalletDebited,
                WalletRejected,
                LoanDisbursed,
                LoanRepaid,
                BankDeposited,
                BankWithdrawn,
                BalancesSwept {}
