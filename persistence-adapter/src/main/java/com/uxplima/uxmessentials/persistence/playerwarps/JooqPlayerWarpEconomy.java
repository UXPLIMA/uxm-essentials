package com.uxplima.uxmessentials.persistence.playerwarps;

import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarps.PLAYER_WARPS;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

import com.uxplima.uxmessentials.economy.application.port.CurrencyBackend;
import com.uxplima.uxmessentials.economy.application.port.CurrencyBackendRegistry;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpEconomy;
import com.uxplima.uxmessentials.playerwarps.domain.ChargeError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class JooqPlayerWarpEconomy extends JooqRepository implements PlayerWarpEconomy {

    private final EconomyProvider economy;
    private final CurrencyRegistry currencies;
    private final CurrencyBackendRegistry backends;
    private final PayoutConfig config;
    private final Predicate<UUID> online;

    private final Logger log;

    public JooqPlayerWarpEconomy(
            Persistence persistence,
            EconomyProvider economy,
            CurrencyRegistry currencies,
            CurrencyBackendRegistry backends,
            PayoutConfig config,
            Predicate<UUID> online,
            Logger log) {
        this(persistence.dsl(), economy, currencies, backends, config, online, log);
    }

    JooqPlayerWarpEconomy(
            DSLContext dsl,
            EconomyProvider economy,
            CurrencyRegistry currencies,
            CurrencyBackendRegistry backends,
            PayoutConfig config,
            Predicate<UUID> online,
            Logger log) {
        super(dsl);
        this.online = Objects.requireNonNull(online, "online");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.backends = Objects.requireNonNull(backends, "backends");
        this.config = Objects.requireNonNull(config, "config");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public Result<String, ChargeError> charge(PlayerRef payer, BigDecimal price, String currencyId) {
        Objects.requireNonNull(payer, "payer");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(currencyId, "currencyId");
        Currency currency = resolve(currencyId);
        return economy.debit(payer, Money.of(currency, price))
                .map(taken -> currency.id().value())
                .mapErr(JooqPlayerWarpEconomy::chargeErrorFor);
    }

    @Override
    public Result<Unit, ChargeError> accrue(PlayerWarpId warp, BigDecimal price, String currencyId) {
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(currencyId, "currencyId");
        Optional<Currency> named = exact(currencyId);
        if (named.isEmpty()) {
            log.warn("event=playerwarp_accrue_unknown_currency warp={} currency={}", warp.value(), currencyId);
            return Result.err(ChargeError.PROVIDER_ERROR);
        }
        Currency currency = named.get();
        BigDecimal net = netOf(currency, Money.of(currency, price).amount());
        try {
            if (bumpBankIn(warp, net, currency.id().value()) == 0) {
                return payOwnerDirectly(warp, currency, net);
            }
        } catch (RuntimeException accrualFailure) {
            log.error(
                    "event=playerwarp_accrue_failed warp=" + warp.value() + " currency="
                            + currency.id().value() + " amount=" + net,
                    accrualFailure);
            return Result.err(ChargeError.ACCRUAL_FAILED);
        }
        autoPayout(warp, currency);
        return Result.ok();
    }

    private Result<Unit, ChargeError> payOwnerDirectly(PlayerWarpId warp, Currency currency, BigDecimal net) {
        Money share = Money.of(currency, net);
        if (payOwner(warp, share)) {
            log.info(
                    "event=playerwarp_accrue_paid_direct warp={} currency={} amount={} reason=bank_holds_other_currency",
                    warp.value(),
                    currency.id().value(),
                    net);
            return Result.ok();
        }
        log.warn(
                "event=playerwarp_accrue_refused warp={} currency={} amount={} reason=bank_currency_mismatch_not_offline",
                warp.value(),
                currency.id().value(),
                net);
        return Result.err(ChargeError.ACCRUAL_FAILED);
    }

    private boolean payOwner(PlayerWarpId warp, Money money) {
        Optional<PlayerRef> owner = ownerOf(warp);
        if (owner.isEmpty()) {
            return false;
        }
        if (!worksOffline(money.currency()) && !online.test(owner.get().uuid())) {
            return false;
        }
        return economy.credit(owner.get(), money).isOk();
    }

    @Override
    public Result<Unit, ChargeError> withdraw(PlayerWarpId warp, PlayerRef to) {
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(to, "to");
        Optional<BankSnapshot> found = snapshot(warp);
        if (found.isEmpty() || found.get().amount().signum() <= 0) {
            return Result.ok();
        }
        BankSnapshot bank = found.get();
        Currency currency = resolve(bank.currencyId());
        if (zeroBank(warp, bank.amount(), bank.currencyId()) == 0) {
            return Result.ok();
        }
        Money payout = Money.of(currency, bank.amount());
        Result<Unit, TransferError> credited = economy.credit(to, payout);
        return credited.isErr() ? failedWithdraw(warp, to, payout, credited.errorOrThrow()) : Result.ok();
    }

    @Override
    public boolean canPayOutOffline(PlayerWarpId warp) {
        Objects.requireNonNull(warp, "warp");
        return snapshot(warp)
                .map(bank -> bank.amount().signum() <= 0 || worksOffline(resolve(bank.currencyId())))
                .orElse(false);
    }

    @Override
    public Result<Unit, ChargeError> collectRent(
            PlayerWarpId warp, PlayerRef owner, BigDecimal amount, String currencyId) {
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        Currency currency = resolve(currencyId);
        BigDecimal due = currency.normalize(amount);
        if (due.signum() <= 0) {
            return Result.ok();
        }
        BigDecimal fromBank = spendBank(warp, currency, due);
        BigDecimal shortfall = currency.normalize(due.subtract(fromBank));
        if (shortfall.signum() <= 0) {
            return Result.ok();
        }
        Result<Unit, TransferError> debited = economy.debit(owner, Money.of(currency, shortfall));
        if (debited.isOk()) {
            return Result.ok();
        }
        refundBank(warp, currency, fromBank);
        return Result.err(chargeErrorFor(debited.errorOrThrow()));
    }

    private BigDecimal spendBank(PlayerWarpId warp, Currency currency, BigDecimal due) {
        Optional<BankSnapshot> found = snapshot(warp);
        if (found.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BankSnapshot bank = found.get();
        if (bank.amount().signum() <= 0 || !resolve(bank.currencyId()).id().equals(currency.id())) {
            return BigDecimal.ZERO;
        }
        BigDecimal use = bank.amount().min(due);
        return deductBankGuarded(warp, bank.amount(), bank.currencyId(), use) == 0 ? BigDecimal.ZERO : use;
    }

    private int deductBankGuarded(PlayerWarpId warp, BigDecimal expected, String currencyId, BigDecimal delta) {
        return write(dsl -> dsl.update(PLAYER_WARPS)
                .set(PLAYER_WARPS.EARNED_AMOUNT, PLAYER_WARPS.EARNED_AMOUNT.sub(delta))
                .where(PLAYER_WARPS.ID.eq(warp.value()))
                .and(PLAYER_WARPS.EARNED_AMOUNT.eq(expected))
                .and(PLAYER_WARPS.EARNED_CURRENCY.eq(currencyId))
                .execute());
    }

    private void refundBank(PlayerWarpId warp, Currency currency, BigDecimal amount) {
        if (amount.signum() <= 0) {
            return;
        }
        reAccrue(warp, Money.of(currency, amount));
    }

    @Override
    public boolean canAfford(PlayerRef who, BigDecimal amount, String currencyId) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        Currency currency = resolve(currencyId);
        return !economy.balance(who, currency).isLessThan(Money.of(currency, amount));
    }

    @Override
    public Result<Unit, ChargeError> refund(PlayerRef to, BigDecimal amount, String currencyId) {
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        Optional<Currency> named = exact(currencyId);
        if (named.isEmpty()) {
            log.warn("event=playerwarp_refund_unknown_currency player={} currency={}", to.uuid(), currencyId);
            return Result.err(ChargeError.PROVIDER_ERROR);
        }
        return economy.credit(to, Money.of(named.get(), amount)).mapErr(JooqPlayerWarpEconomy::chargeErrorFor);
    }

    @Override
    public Result<Unit, ChargeError> chargeOwner(PlayerRef owner, BigDecimal amount, String currencyId) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        Currency currency = resolve(currencyId);
        BigDecimal due = currency.normalize(amount);
        if (due.signum() <= 0) {
            return Result.ok();
        }
        return economy.debit(owner, Money.of(currency, due)).mapErr(JooqPlayerWarpEconomy::chargeErrorFor);
    }

    private BigDecimal netOf(Currency currency, BigDecimal price) {
        BigDecimal cut = currency.normalize(price.multiply(config.cutPercent()).movePointLeft(2));
        return currency.normalize(price.subtract(cut));
    }

    private int bumpBankIn(PlayerWarpId warp, BigDecimal delta, String currencyId) {
        return write(dsl -> dsl.update(PLAYER_WARPS)
                .set(PLAYER_WARPS.EARNED_AMOUNT, PLAYER_WARPS.EARNED_AMOUNT.add(delta))
                .set(PLAYER_WARPS.EARNED_CURRENCY, currencyId)
                .where(PLAYER_WARPS.ID.eq(warp.value()))
                .and(PLAYER_WARPS.EARNED_AMOUNT.eq(BigDecimal.ZERO).or(PLAYER_WARPS.EARNED_CURRENCY.eq(currencyId)))
                .execute());
    }

    private int zeroBank(PlayerWarpId warp, BigDecimal expected, String currencyId) {
        return write(dsl -> dsl.update(PLAYER_WARPS)
                .set(PLAYER_WARPS.EARNED_AMOUNT, BigDecimal.ZERO)
                .where(PLAYER_WARPS.ID.eq(warp.value()))
                .and(PLAYER_WARPS.EARNED_AMOUNT.eq(expected))
                .and(PLAYER_WARPS.EARNED_CURRENCY.eq(currencyId))
                .execute());
    }

    private Result<Unit, ChargeError> failedWithdraw(
            PlayerWarpId warp, PlayerRef to, Money payout, TransferError error) {
        reAccrue(warp, payout);
        log.error(
                "event=playerwarp_withdraw_discrepancy warp=" + warp.value() + " owner=" + to.uuid() + " name="
                        + to.name() + " currency=" + payout.currency().id().value() + " amount=" + payout.amount(),
                new IllegalStateException("withdraw credit rejected after bank zeroed: " + error));
        return Result.err(ChargeError.PROVIDER_ERROR);
    }

    private void reAccrue(PlayerWarpId warp, Money payout) {
        try {
            if (bumpBankIn(warp, payout.amount(), payout.currency().id().value()) == 0 && !payOwner(warp, payout)) {
                log.error(
                        "event=playerwarp_reaccrue_lost warp=" + warp.value() + " currency="
                                + payout.currency().id().value() + " amount=" + payout.amount(),
                        new IllegalStateException(
                                "re-accrue affected 0 rows: warp gone or bank holds another currency"));
            }
        } catch (RuntimeException reAccrualFailure) {
            log.error(
                    "event=playerwarp_reaccrue_failed warp=" + warp.value() + " currency="
                            + payout.currency().id().value() + " amount=" + payout.amount(),
                    reAccrualFailure);
        }
    }

    private void autoPayout(PlayerWarpId warp, Currency currency) {
        if (!config.autoPayout() || !worksOffline(currency)) {
            return;
        }
        try {
            ownerOf(warp).ifPresent(owner -> withdraw(warp, owner));
        } catch (RuntimeException payoutFailure) {
            log.warn(
                    "event=playerwarp_auto_payout_failed warp={} currency={} reason={}",
                    warp.value(),
                    currency.id().value(),
                    payoutFailure.toString());
        }
    }

    private boolean worksOffline(Currency currency) {
        return backends.find(currency.backendId())
                .map(CurrencyBackend::worksOffline)
                .orElse(false);
    }

    private Currency resolve(String currencyId) {
        if (currencyId.equalsIgnoreCase("default")) {
            return currencies.defaultCurrency();
        }
        return currencies.all().stream()
                .filter(currency -> currency.id().value().equalsIgnoreCase(currencyId))
                .findFirst()
                .orElse(currencies.defaultCurrency());
    }

    private Optional<Currency> exact(String currencyId) {
        if (currencyId.equalsIgnoreCase("default")) {
            return Optional.of(currencies.defaultCurrency());
        }
        return currencies.all().stream()
                .filter(currency -> currency.id().value().equalsIgnoreCase(currencyId))
                .findFirst();
    }

    private Optional<PlayerRef> ownerOf(PlayerWarpId warp) {
        return snapshot(warp).map(BankSnapshot::owner);
    }

    private Optional<BankSnapshot> snapshot(PlayerWarpId warp) {
        return read(dsl -> dsl.select(
                        PLAYER_WARPS.OWNER,
                        PLAYER_WARPS.OWNER_NAME,
                        PLAYER_WARPS.EARNED_AMOUNT,
                        PLAYER_WARPS.EARNED_CURRENCY)
                .from(PLAYER_WARPS)
                .where(PLAYER_WARPS.ID.eq(warp.value()))
                .fetchOptional()
                .map(row -> new BankSnapshot(playerRef(row.value1(), row.value2()), row.value3(), row.value4())));
    }

    private static PlayerRef playerRef(String uuid, @Nullable String name) {
        UUID id = UUID.fromString(uuid);
        return new PlayerRef(id, name != null ? name : uuid);
    }

    private static ChargeError chargeErrorFor(TransferError error) {
        return error == TransferError.INSUFFICIENT_FUNDS ? ChargeError.INSUFFICIENT_FUNDS : ChargeError.PROVIDER_ERROR;
    }

    private record BankSnapshot(PlayerRef owner, BigDecimal amount, String currencyId) {}

    public record PayoutConfig(BigDecimal cutPercent, boolean autoPayout) {

        private static final BigDecimal MAX_PERCENT = BigDecimal.valueOf(100);

        public PayoutConfig {
            Objects.requireNonNull(cutPercent, "cutPercent");
            cutPercent = cutPercent.max(BigDecimal.ZERO).min(MAX_PERCENT);
        }
    }
}
