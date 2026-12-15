package com.uxplima.uxmessentials.persistence.economy;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.application.port.AccountSweep;
import com.uxplima.uxmessentials.economy.application.port.PayPreferences;
import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import com.uxplima.uxmessentials.economy.application.port.WorthOverrideStore;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WalletRepositories {

    private WalletRepositories() {}

    public static WalletLedger ledger(
            Persistence persistence,
            CurrencyRegistry currencies,
            Scheduler scheduler,
            Logger log,
            Clock clock,
            Duration writeDebounce,
            Duration batchFlush) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(clock, "clock");
        WalletRepository repository =
                new CachedWalletRepository(new JooqWalletRepository(persistence.dsl(), currencies, clock));
        DebouncedWalletWriter writer = new DebouncedWalletWriter(repository, scheduler, log, writeDebounce);
        TransactionTelemetry telemetry = new TransactionTelemetry(persistence.dsl(), scheduler, log, batchFlush);
        return new WalletLedger(repository, writer, telemetry);
    }

    public static WalletRepository repository(Persistence persistence, CurrencyRegistry currencies, Clock clock) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(clock, "clock");
        return new CachedWalletRepository(new JooqWalletRepository(persistence.dsl(), currencies, clock));
    }

    public static CachedWalletRepository cachedConcrete(
            Persistence persistence, CurrencyRegistry currencies, Clock clock) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(clock, "clock");
        return new CachedWalletRepository(new JooqWalletRepository(persistence.dsl(), currencies, clock));
    }

    public static WalletLedger ledgerOver(
            WalletRepository repository,
            Persistence persistence,
            Scheduler scheduler,
            Logger log,
            Duration writeDebounce,
            Duration batchFlush) {
        Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(log, "log");
        DebouncedWalletWriter writer = new DebouncedWalletWriter(repository, scheduler, log, writeDebounce);
        TransactionTelemetry telemetry = new TransactionTelemetry(persistence.dsl(), scheduler, log, batchFlush);
        return new WalletLedger(repository, writer, telemetry);
    }

    public static AccountSweep accountSweep(
            Persistence persistence,
            TransactionTelemetry telemetry,
            CurrencyRegistry currencies,
            Clock clock,
            Logger log) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(telemetry, "telemetry");
        return new JooqAccountSweep(
                persistence.dsl(), telemetry::reserveIds, telemetry::windIdsForward, currencies, clock, log);
    }

    public static com.uxplima.uxmessentials.economy.application.port.ItemDeliveryQueue itemDeliveries(
            Persistence persistence, Clock clock) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqItemDeliveries(persistence.dsl(), clock);
    }

    public static PayPreferences payPreferences(Persistence persistence, boolean toggleDefault) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPayPreferences(persistence.dsl(), toggleDefault);
    }

    public static WorthOverrideStore worthOverrideStore(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqWorthOverrideStore(persistence.dsl());
    }

    public static com.uxplima.uxmessentials.economy.application.port.PendingTransactionRepository
            pendingTransactionRepository(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPendingTransactionRepository(persistence.dsl());
    }

    public static com.uxplima.uxmessentials.economy.application.port.ItemReturnStore itemReturnStore(
            Persistence persistence, Clock clock) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqItemReturnStore(persistence.dsl(), clock);
    }

    public static com.uxplima.uxmessentials.economy.application.port.EconomyMaintenance maintenance(
            Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqEconomyMaintenance(persistence.dsl());
    }

    public static com.uxplima.uxmessentials.economy.application.port.BanknoteStore banknoteStore(
            Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqBanknoteStore(persistence.dsl());
    }

    public static com.uxplima.uxmessentials.economy.application.port.BankRepository bankRepository(
            Persistence persistence, CurrencyRegistry currencies, Clock clock) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(clock, "clock");
        return new JooqBankRepository(persistence.dsl(), currencies, clock);
    }

    public static com.uxplima.uxmessentials.economy.application.port.LoanRepository loanRepository(
            Persistence persistence, CurrencyRegistry currencies, Clock clock) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(clock, "clock");
        return new JooqLoanRepository(persistence.dsl(), currencies, clock);
    }

    public static EconomyBackupManager backupManager(
            Persistence persistence,
            WalletRepository walletRepository,
            CurrencyRegistry currencies,
            java.io.File dataFolder) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(walletRepository, "walletRepository");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(dataFolder, "dataFolder");
        return new EconomyBackupManager(persistence.dsl(), walletRepository, currencies, dataFolder);
    }
}
