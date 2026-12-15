package com.uxplima.uxmessentials.economy.adapter.outbound.backend;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Server;

import com.uxplima.uxmessentials.economy.application.port.BaltopRow;
import com.uxplima.uxmessentials.economy.application.port.CurrencyBackend;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.Precision;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.shared.adapter.outbound.BoundedAwait;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmlib.condition.action.NameFill;

public final class PlaceholderCurrencyBackend implements CurrencyBackend {

    private static final Duration BALANCE_TIMEOUT = Duration.ofSeconds(2);

    private final String id;
    private final String balancePlaceholder;
    private final String giveCommand;
    private final String takeCommand;
    private final boolean worksOffline;
    private final Precision precision;
    private final Server server;
    private final Logger log;
    private final Scheduler scheduler;
    private final BalanceReader reader;
    private final AtomicBoolean warned = new AtomicBoolean();

    @FunctionalInterface
    interface BalanceReader {
        String resolve(UUID player, String placeholder);
    }

    PlaceholderCurrencyBackend(
            String name,
            String balancePlaceholder,
            String giveCommand,
            String takeCommand,
            boolean worksOffline,
            Precision precision,
            Server server,
            Logger log,
            Scheduler scheduler,
            BalanceReader reader) {
        this.id = "placeholder:" + Objects.requireNonNull(name, "name");
        this.balancePlaceholder = Objects.requireNonNull(balancePlaceholder, "balancePlaceholder");
        this.giveCommand = Objects.requireNonNull(giveCommand, "giveCommand");
        this.takeCommand = Objects.requireNonNull(takeCommand, "takeCommand");
        this.worksOffline = worksOffline;
        this.precision = Objects.requireNonNull(precision, "precision");
        this.server = Objects.requireNonNull(server, "server");
        this.log = Objects.requireNonNull(log, "log");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.reader = Objects.requireNonNull(reader, "reader");
    }

    public static CurrencyBackend fromConfig(
            String name, ConfigStore config, Server server, Logger log, Scheduler scheduler) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(scheduler, "scheduler");
        String root = "backends.placeholder." + name;
        String balancePlaceholder = config.getString(root + ".balance-placeholder", "");
        String giveCommand = config.getString(root + ".give-command", "");
        String takeCommand = config.getString(root + ".take-command", "");
        validateCommand(name, "give-command", giveCommand);
        validateCommand(name, "take-command", takeCommand);
        Precision precision = config.getBoolean(root + ".integral", false) ? Precision.INTEGRAL : Precision.DECIMAL;
        boolean worksOffline = config.getBoolean(root + ".works-offline", false);
        return new PlaceholderCurrencyBackend(
                name,
                balancePlaceholder,
                giveCommand,
                takeCommand,
                worksOffline,
                precision,
                server,
                log,
                scheduler,
                (uuid, placeholder) -> PlaceholderApiSupport.valueBridge(uuid).apply(placeholder));
    }

    static Optional<String> renderCommand(String template, String playerName, String amount) {
        return NameFill.into(template, playerName)
                .map(command -> command.replace("%amount%", amount).replace("%price%", amount));
    }

    static void validateCommand(String currency, String setting, String template) {
        if (!template.contains("%amount%") && !template.contains("%price%")) {
            throw new IllegalArgumentException(
                    "currency " + currency + ": " + setting + " must contain %amount% (or %price%); got: " + template);
        }
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public boolean available() {
        return PlaceholderApiSupport.isPresent();
    }

    @Override
    public boolean worksOffline() {
        return worksOffline;
    }

    @Override
    public boolean atomicDebit() {
        return false;
    }

    @Override
    public Precision precision() {
        return precision;
    }

    @Override
    public Money balance(PlayerRef owner, Currency currency) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(currency, "currency");
        if (scheduler.onGlobalThread()) {
            return readBalance(owner, currency);
        }
        CompletableFuture<Money> resolved = new CompletableFuture<>();
        scheduler.onGlobal(() -> resolved.complete(readBalance(owner, currency)));
        try {
            return BoundedAwait.get(resolved, BALANCE_TIMEOUT, "placeholder balance " + id);
        } catch (IllegalStateException stalled) {
            return degrade(currency, "balance_timeout");
        }
    }

    private Money readBalance(PlayerRef owner, Currency currency) {
        String text;
        try {
            text = reader.resolve(owner.uuid(), balancePlaceholder);
        } catch (RuntimeException failure) {
            return degrade(currency, "resolve_failed");
        }
        try {
            return Money.of(currency, new BigDecimal(text.trim()));
        } catch (NumberFormatException unparseable) {
            return degrade(currency, "unparseable_balance");
        }
    }

    private Money degrade(Currency currency, String reason) {
        if (warned.compareAndSet(false, true)) {
            log.warn("event=currency_backend_failed id={} reason=" + reason, id);
        }
        return Money.zero(currency);
    }

    @Override
    public Result<Unit, TransferError> credit(PlayerRef owner, Money amount) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(amount, "amount");
        return dispatch(giveCommand, owner, amount);
    }

    @Override
    public Result<Unit, TransferError> debit(PlayerRef owner, Money amount) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(amount, "amount");
        if (balance(owner, amount.currency()).isLessThan(amount)) {
            return Result.err(TransferError.INSUFFICIENT_FUNDS);
        }
        return dispatch(takeCommand, owner, amount);
    }

    @Override
    public List<BaltopRow> top(Currency currency, int limit) {
        Objects.requireNonNull(currency, "currency");
        return List.of();
    }

    private Result<Unit, TransferError> dispatch(String template, PlayerRef owner, Money amount) {
        String value =
                ReflectiveCurrencyBackend.toBackendScale(amount, precision).toPlainString();
        Optional<String> rendered = renderCommand(template, owner.name(), value);
        if (rendered.isEmpty()) {
            log.warn("event=currency_backend_refused id={} player={} reason=not_an_account_name", id, owner.uuid());
            return Result.err(TransferError.CURRENCY_UNSUPPORTED);
        }
        scheduler.onGlobal(() -> server.dispatchCommand(server.getConsoleSender(), rendered.get()));
        return Result.ok();
    }
}
