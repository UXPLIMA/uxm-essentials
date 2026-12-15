package com.uxplima.uxmessentials.economy.adapter.vault;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;

import com.uxplima.uxmessentials.economy.application.MoneyFormat;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import net.milkbowl.vault.economy.EconomyResponse.ResponseType;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
@SuppressWarnings("deprecation")
public final class NativeVaultEconomy implements Economy {

    private static final String NOT_A_BANK = "uxmEssentials has no named bank accounts";
    private static final String UNKNOWN_PLAYER = "unknown player";
    private static final String AMBIGUOUS_PLAYER =
            "several accounts have this name in different case; call the UUID method for the one meant";
    private static final String NEGATIVE_AMOUNT = "amount must not be negative";
    private static final String LOOKUP_FAILED = "the player lookup failed, so nothing moved; try again";
    private static final String UNREACHABLE =
            "the ledger failed during the change and cannot say whether it was stored; check the balance";

    private static final Duration LOG_EVERY = Duration.ofMinutes(1);

    private final EconomyProvider provider;
    private final Currency currency;
    private final Server server;
    private final PlayerLookup players;
    private final Logger log;
    private final LongSupplier nanos;
    private final AtomicLong nextLogAt = new AtomicLong();
    private final AtomicBoolean loggedOnce = new AtomicBoolean();
    private final AtomicInteger suppressed = new AtomicInteger();

    public NativeVaultEconomy(
            EconomyProvider provider, Currency currency, Server server, PlayerLookup players, Logger log) {
        this(provider, currency, server, players, log, System::nanoTime);
    }

    NativeVaultEconomy(
            EconomyProvider provider,
            Currency currency,
            Server server,
            PlayerLookup players,
            Logger log,
            LongSupplier nanos) {
        this.provider = Objects.requireNonNull(provider, "provider");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.server = Objects.requireNonNull(server, "server");
        this.players = Objects.requireNonNull(players, "players");
        this.log = Objects.requireNonNull(log, "log");
        this.nanos = Objects.requireNonNull(nanos, "nanos");
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public String getName() {
        return "uxmEssentials";
    }

    @Override
    public boolean hasBankSupport() {
        return false;
    }

    @Override
    public int fractionalDigits() {
        return currency.precision();
    }

    @Override
    public String format(double amount) {
        return MoneyFormat.withSymbol(Money.of(currency, BigDecimal.valueOf(amount)));
    }

    @Override
    public String currencyNamePlural() {
        return currency.plural();
    }

    @Override
    public String currencyNameSingular() {
        return currency.id().value();
    }

    @Override
    public boolean hasAccount(OfflinePlayer player) {
        return provider.hasAccount(ref(player), currency);
    }

    @Override
    public boolean hasAccount(OfflinePlayer player, String world) {
        return hasAccount(player);
    }

    @Override
    public boolean hasAccount(String name) {
        OfflinePlayer player = cached("hasAccount", name);
        return player != null && hasAccount(player);
    }

    @Override
    public boolean hasAccount(String name, String world) {
        return hasAccount(name);
    }

    @Override
    public double getBalance(OfflinePlayer player) {
        PlayerRef owner = ref(player);
        try {
            return provider.balance(owner, currency).amount().doubleValue();
        } catch (RuntimeException unreachable) {
            logFailure("balance", owner, Money.zero(currency), unreachable);
            return 0d;
        }
    }

    @Override
    public double getBalance(OfflinePlayer player, String world) {
        return getBalance(player);
    }

    @Override
    public double getBalance(String name) {
        OfflinePlayer player = cached("getBalance", name);
        return player == null ? 0d : getBalance(player);
    }

    @Override
    public double getBalance(String name, String world) {
        return getBalance(name);
    }

    @Override
    public boolean has(OfflinePlayer player, double amount) {
        return getBalance(player) >= amount;
    }

    @Override
    public boolean has(OfflinePlayer player, String world, double amount) {
        return has(player, amount);
    }

    @Override
    public boolean has(String name, double amount) {
        OfflinePlayer player = cached("has", name);
        return player != null && has(player, amount);
    }

    @Override
    public boolean has(String name, String world, double amount) {
        return has(name, amount);
    }

    @Override
    public EconomyResponse withdrawPlayer(OfflinePlayer player, double amount) {
        if (amount < 0) {
            return failure(0d, getBalance(player), NEGATIVE_AMOUNT);
        }
        PlayerRef owner = ref(player);
        Money moved = Money.of(currency, BigDecimal.valueOf(amount));
        Money before;
        try {
            before = provider.balance(owner, currency);
        } catch (RuntimeException unreachable) {
            logFailure("withdraw", owner, moved, unreachable);
            return failure(amount, 0d, UNREACHABLE);
        }
        try {
            if (provider.debit(owner, moved).isErr()) {
                return failure(amount, before.amount().doubleValue(), "insufficient funds");
            }
        } catch (RuntimeException unreachable) {
            logFailure("withdraw", owner, moved, unreachable);
            return failure(amount, before.amount().doubleValue(), UNREACHABLE);
        }
        return success(amount, before.minus(moved).amount().doubleValue());
    }

    @Override
    public EconomyResponse withdrawPlayer(OfflinePlayer player, String world, double amount) {
        return withdrawPlayer(player, amount);
    }

    @Override
    public EconomyResponse withdrawPlayer(String name, double amount) {
        NameMatch match = match("withdraw", name);
        if (match == null) {
            return failure(amount, 0d, LOOKUP_FAILED);
        }
        OfflinePlayer player = account(match);
        return player == null ? failure(amount, 0d, refusal(match)) : withdrawPlayer(player, amount);
    }

    @Override
    public EconomyResponse withdrawPlayer(String name, String world, double amount) {
        return withdrawPlayer(name, amount);
    }

    @Override
    public EconomyResponse depositPlayer(OfflinePlayer player, double amount) {
        if (amount < 0) {
            return failure(0d, getBalance(player), NEGATIVE_AMOUNT);
        }
        PlayerRef owner = ref(player);
        Money moved = Money.of(currency, BigDecimal.valueOf(amount));
        Money before;
        try {
            before = provider.balance(owner, currency);
        } catch (RuntimeException unreachable) {
            logFailure("deposit", owner, moved, unreachable);
            return failure(amount, 0d, UNREACHABLE);
        }
        try {
            if (provider.credit(owner, moved).isErr()) {
                return failure(amount, before.amount().doubleValue(), "the balance ceiling would be passed");
            }
        } catch (RuntimeException unreachable) {
            logFailure("deposit", owner, moved, unreachable);
            return failure(amount, before.amount().doubleValue(), UNREACHABLE);
        }
        return success(amount, before.plus(moved).amount().doubleValue());
    }

    private void logFailure(String op, PlayerRef owner, Money moved, RuntimeException failure) {
        if (!logDue()) {
            return;
        }
        log.error(
                "event=vault_write_failed op=" + op + " owner=" + owner.uuid() + " amount="
                        + moved.amount().toPlainString() + " currency="
                        + currency.id().value() + " suppressed="
                        + suppressed.getAndSet(0) + " (the outcome is not known; check the balance)",
                failure);
    }

    private void logLookupFailure(String op, String name, RuntimeException failure) {
        if (!logDue()) {
            return;
        }
        log.error(
                "event=vault_lookup_failed op=" + op + " name=" + name + " suppressed=" + suppressed.getAndSet(0)
                        + " (nothing moved)",
                failure);
    }

    private boolean logDue() {
        long now = nanos.getAsLong();
        if (loggedOnce.compareAndSet(false, true)) {
            nextLogAt.set(now + LOG_EVERY.toNanos());
            return true;
        }
        long due = nextLogAt.get();
        if (now - due < 0 || !nextLogAt.compareAndSet(due, now + LOG_EVERY.toNanos())) {
            suppressed.incrementAndGet();
            return false;
        }
        return true;
    }

    @Override
    public EconomyResponse depositPlayer(OfflinePlayer player, String world, double amount) {
        return depositPlayer(player, amount);
    }

    @Override
    public EconomyResponse depositPlayer(String name, double amount) {
        NameMatch match = match("deposit", name);
        if (match == null) {
            return failure(amount, 0d, LOOKUP_FAILED);
        }
        OfflinePlayer player = account(match);
        return player == null ? failure(amount, 0d, refusal(match)) : depositPlayer(player, amount);
    }

    @Override
    public EconomyResponse depositPlayer(String name, String world, double amount) {
        return depositPlayer(name, amount);
    }

    @Override
    public boolean createPlayerAccount(OfflinePlayer player) {
        provider.ensureAccount(ref(player), currency);
        return true;
    }

    @Override
    public boolean createPlayerAccount(OfflinePlayer player, String world) {
        return createPlayerAccount(player);
    }

    @Override
    public boolean createPlayerAccount(String name) {
        OfflinePlayer player = cached("createPlayerAccount", name);
        return player != null && createPlayerAccount(player);
    }

    @Override
    public boolean createPlayerAccount(String name, String world) {
        return createPlayerAccount(name);
    }

    @Override
    public EconomyResponse createBank(String name, OfflinePlayer owner) {
        return noBanks();
    }

    @Override
    public EconomyResponse createBank(String name, String owner) {
        return noBanks();
    }

    @Override
    public EconomyResponse deleteBank(String name) {
        return noBanks();
    }

    @Override
    public EconomyResponse bankBalance(String name) {
        return noBanks();
    }

    @Override
    public EconomyResponse bankHas(String name, double amount) {
        return noBanks();
    }

    @Override
    public EconomyResponse bankWithdraw(String name, double amount) {
        return noBanks();
    }

    @Override
    public EconomyResponse bankDeposit(String name, double amount) {
        return noBanks();
    }

    @Override
    public EconomyResponse isBankOwner(String name, OfflinePlayer player) {
        return noBanks();
    }

    @Override
    public EconomyResponse isBankOwner(String name, String player) {
        return noBanks();
    }

    @Override
    public EconomyResponse isBankMember(String name, OfflinePlayer player) {
        return noBanks();
    }

    @Override
    public EconomyResponse isBankMember(String name, String player) {
        return noBanks();
    }

    @Override
    public List<String> getBanks() {
        return List.of();
    }

    private PlayerRef ref(OfflinePlayer player) {
        Objects.requireNonNull(player, "player");
        String name = player.getName();
        return new PlayerRef(
                player.getUniqueId(), name == null ? player.getUniqueId().toString() : name);
    }

    private @Nullable OfflinePlayer cached(String op, String name) {
        NameMatch match = match(op, name);
        return match == null ? null : account(match);
    }

    private @Nullable NameMatch match(String op, String name) {
        Objects.requireNonNull(name, "name");
        try {
            return players.matchByName(name);
        } catch (RuntimeException unreadable) {
            logLookupFailure(op, name, unreadable);
            return null;
        }
    }

    private @Nullable OfflinePlayer account(NameMatch match) {
        return match.player()
                .map(found -> server.getOfflinePlayer(found.uuid()))
                .orElse(null);
    }

    private static String refusal(NameMatch match) {
        return match instanceof NameMatch.Ambiguous ? AMBIGUOUS_PLAYER : UNKNOWN_PLAYER;
    }

    private static EconomyResponse success(double amount, double balance) {
        return new EconomyResponse(amount, balance, ResponseType.SUCCESS, "");
    }

    private static EconomyResponse failure(double amount, double balance, String reason) {
        return new EconomyResponse(amount, balance, ResponseType.FAILURE, reason);
    }

    private static EconomyResponse noBanks() {
        return new EconomyResponse(0d, 0d, ResponseType.NOT_IMPLEMENTED, NOT_A_BANK);
    }
}
