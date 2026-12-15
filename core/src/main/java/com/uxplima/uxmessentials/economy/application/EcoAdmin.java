package com.uxplima.uxmessentials.economy.application;

import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.application.port.AccountSweep.SweepOutcome;
import com.uxplima.uxmessentials.economy.application.port.AccountSweep.SweepStatus;
import com.uxplima.uxmessentials.economy.application.port.EconomyAudit;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.application.port.TransactionHistory;
import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.EconomyReason;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.SweepKind;
import com.uxplima.uxmessentials.economy.domain.SweepScope;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class EcoAdmin {

    private final EconomyProvider economy;
    private final WalletRepository repository;
    private final EconomyAudit audit;
    private final EconomyNotifier notifier;
    private final TransactionHistory history;
    private final SweepRunner sweeps;
    private final Clock clock;

    public EcoAdmin(
            EconomyProvider economy,
            WalletRepository repository,
            EconomyAudit audit,
            EconomyNotifier notifier,
            TransactionHistory history,
            SweepRunner sweeps,
            Clock clock) {
        this.economy = Objects.requireNonNull(economy, "economy");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.history = Objects.requireNonNull(history, "history");
        this.sweeps = Objects.requireNonNull(sweeps, "sweeps");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Result<Unit, TransferError> give(PlayerRef actor, PlayerRef target, Money amount) {
        return single(actor, target, amount, true, EconomyReason.ADMIN_GIVE, EconomyMessageKey.ECO_ADMIN_GIVEN);
    }

    public Result<Unit, TransferError> take(PlayerRef actor, PlayerRef target, Money amount) {
        return single(actor, target, amount, false, EconomyReason.ADMIN_TAKE, EconomyMessageKey.ECO_ADMIN_TAKEN);
    }

    public Result<Unit, TransferError> set(PlayerRef actor, PlayerRef target, Money amount) {
        validate(actor, target, amount);
        repository.ensureOwner(target);
        Money before = economy.balance(target, amount.currency());
        if (!settle(target, amount)) {
            return notSet(actor, amount);
        }
        recordNetChange(target, before, amount, EconomyReason.ADMIN_SET);
        audit.adminMutation(actor, target, amount, EconomyReason.ADMIN_SET);
        notify(actor, target, amount, EconomyMessageKey.ECO_ADMIN_SET);
        return Result.ok();
    }

    public Result<Unit, TransferError> reset(PlayerRef actor, PlayerRef target, Currency currency) {
        Money starting = Money.of(currency, currency.starting());
        validate(actor, target, starting);
        repository.ensureOwner(target);
        Money before = economy.balance(target, currency);
        if (!settle(target, starting)) {
            return notSet(actor, starting);
        }
        recordNetChange(target, before, starting, EconomyReason.ADMIN_RESET);
        audit.adminMutation(actor, target, starting, EconomyReason.ADMIN_RESET);
        notify(actor, target, starting, EconomyMessageKey.ECO_ADMIN_RESET);
        return Result.ok();
    }

    public int giveAll(PlayerRef actor, Money amount, SweepScope scope) {
        validateBulk(actor, amount);
        return sweep(actor, SweepKind.CREDIT, scope, amount, EconomyReason.ADMIN_GIVEALL);
    }

    public int giveOnline(PlayerRef actor, List<PlayerRef> online, Money amount) {
        validateBulk(actor, amount);
        DeliverSweptItems.OnlineGive given = sweeps.deferred(amount.currency())
                ? sweeps.giveOnline(List.copyOf(online), amount, EconomyReason.ADMIN_GIVEALL)
                : new DeliverSweptItems.OnlineGive(creditEach(online, amount), 0);
        int affected = given.players();
        audit.bulkMutation(actor, amount, affected, EconomyReason.ADMIN_GIVEALL);
        notifier.send(
                actor,
                EconomyMessageKey.ECO_ADMIN_GIVEALL_ONLINE,
                Map.of("count", Integer.toString(affected), "amount", notifier.amount(amount)));
        if (given.heldBack() > 0) {
            notifier.send(
                    actor,
                    EconomyMessageKey.ECO_ADMIN_GIVEALL_ONLINE_HELD,
                    Map.of("count", Integer.toString(given.heldBack())));
        }
        return affected;
    }

    private int creditEach(List<PlayerRef> online, Money amount) {
        int affected = 0;
        for (PlayerRef target : List.copyOf(online)) {
            repository.ensureOwner(target);
            if (economy.credit(target, amount).isOk()) {
                history.recordCredit(ownerId(target), amount, EconomyReason.ADMIN_GIVEALL, clock.millis());
                affected++;
            }
        }
        return affected;
    }

    public Result<Unit, TransferError> giveRandom(PlayerRef actor, PlayerRef chosen, Money amount) {
        validate(actor, chosen, amount);
        repository.ensureOwner(chosen);
        Result<Unit, TransferError> result = economy.credit(chosen, amount);
        if (result.isErr()) {
            return result;
        }
        history.recordCredit(ownerId(chosen), amount, EconomyReason.ADMIN_GIVERANDOM, clock.millis());
        audit.bulkMutation(actor, amount, 1, EconomyReason.ADMIN_GIVERANDOM);
        notifier.send(
                actor,
                EconomyMessageKey.ECO_ADMIN_GIVERANDOM,
                Map.of("player", chosen.name(), "amount", notifier.amount(amount)));
        return Result.ok();
    }

    public Result<Money, TransferError> giveRandomRange(PlayerRef actor, PlayerRef target, Money min, Money max) {
        validate(actor, target, min);
        Objects.requireNonNull(max, "max");
        if (!min.currency().equals(max.currency())) {
            throw new IllegalArgumentException("currencies must match");
        }
        if (min.amount().compareTo(max.amount()) > 0) {
            throw new IllegalArgumentException("min must be less than or equal to max");
        }

        Money amount = randomInRange(min, max);

        repository.ensureOwner(target);
        Result<Unit, TransferError> result = economy.credit(target, amount);
        if (result.isErr()) {
            return Result.err(result.errorOrThrow());
        }
        history.recordCredit(ownerId(target), amount, EconomyReason.ADMIN_GIVE, clock.millis());
        audit.adminMutation(actor, target, amount, EconomyReason.ADMIN_GIVE);
        notifier.send(
                actor,
                EconomyMessageKey.ECO_ADMIN_GIVEN,
                Map.of("player", target.name(), "amount", notifier.amount(amount)));
        return Result.ok(amount);
    }

    public int resetAll(PlayerRef actor, Currency currency, SweepScope scope) {
        Money starting = Money.of(currency, currency.starting());
        validateBulk(actor, starting);
        return sweep(actor, SweepKind.RESET, scope, starting, EconomyReason.ADMIN_RESETALL);
    }

    public void resumeSweeps() {
        sweeps.resumeUnfinished();
    }

    public void listSweeps(PlayerRef actor) {
        Objects.requireNonNull(actor, "actor");
        List<SweepStatus> unfinished = sweeps.unfinished();
        if (unfinished.isEmpty()) {
            notifier.send(actor, EconomyMessageKey.ECO_ADMIN_SWEEPS_NONE, Map.of());
            return;
        }
        notifier.send(
                actor, EconomyMessageKey.ECO_ADMIN_SWEEPS_HEADER, Map.of("count", Integer.toString(unfinished.size())));
        for (SweepStatus status : unfinished) {
            Map<String, String> values = new HashMap<>();
            values.put("id", SweepRunner.shortId(status.id()));
            values.put("kind", status.kind() == SweepKind.CREDIT ? "giveall" : "resetall");
            values.put("amount", amount(status));
            values.put("currency", status.currency());
            values.put("scope", status.scope().name().toLowerCase(Locale.ROOT));
            values.put("state", status.state().name().toLowerCase(Locale.ROOT));
            values.put("count", Integer.toString(status.total().changed()));
            values.put("actor", status.actor().name());
            notifier.send(actor, EconomyMessageKey.ECO_ADMIN_SWEEPS_ENTRY, values);
            String error = status.lastError();
            if (error != null) {
                notifier.send(actor, EconomyMessageKey.ECO_ADMIN_SWEEPS_ERROR, Map.of("error", error));
            }
        }
    }

    public boolean cancelSweep(PlayerRef actor, String id) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(id, "id");
        Optional<SweepStatus> cancelled = sweeps.cancel(actor, id);
        if (cancelled.isEmpty()) {
            notifier.send(actor, EconomyMessageKey.ECO_ADMIN_SWEEP_UNKNOWN, Map.of("id", id));
            return false;
        }
        SweepStatus status = cancelled.get();
        currency(status.currency())
                .ifPresent(currency -> audit.bulkMutation(
                        status.actor(),
                        Money.of(currency, status.amount()),
                        status.total().changed(),
                        status.reason()));
        notifier.send(
                actor,
                EconomyMessageKey.ECO_ADMIN_SWEEP_CANCELLED,
                Map.of(
                        "id",
                        SweepRunner.shortId(status.id()),
                        "count",
                        Integer.toString(status.total().changed())));
        return true;
    }

    private Optional<Currency> currency(String id) {
        return economy.currencies().stream()
                .filter(currency -> currency.id().value().equals(id))
                .findFirst();
    }

    private String amount(SweepStatus status) {
        return currency(status.currency())
                .map(currency -> notifier.amount(Money.of(currency, status.amount())))
                .orElseGet(() -> status.amount().stripTrailingZeros().toPlainString());
    }

    private int sweep(PlayerRef actor, SweepKind kind, SweepScope scope, Money amount, EconomyReason reason) {
        Objects.requireNonNull(scope, "scope");
        SweepOutcome outcome = sweeps.start(kind, scope, amount, reason, actor);
        return outcome == null ? 0 : outcome.changed();
    }

    private static Money randomInRange(Money min, Money max) {
        Currency currency = min.currency();
        java.math.BigDecimal range = max.amount().subtract(min.amount());
        double fraction = java.util.concurrent.ThreadLocalRandom.current().nextDouble();
        java.math.BigDecimal offset = range.multiply(java.math.BigDecimal.valueOf(fraction));
        java.math.BigDecimal value =
                min.amount().add(offset).setScale(currency.precision(), java.math.RoundingMode.HALF_UP);
        return Money.of(currency, value);
    }

    private Result<Unit, TransferError> single(
            PlayerRef actor,
            PlayerRef target,
            Money amount,
            boolean credit,
            EconomyReason reason,
            EconomyMessageKey feedback) {
        validate(actor, target, amount);
        repository.ensureOwner(target);
        Result<Unit, TransferError> result = credit ? economy.credit(target, amount) : economy.debit(target, amount);
        if (result.isErr()) {
            if (!credit && result.errorOrThrow() == TransferError.INSUFFICIENT_FUNDS) {
                notifier.send(
                        actor,
                        EconomyMessageKey.ECO_ADMIN_TAKE_SHORT,
                        Map.of(
                                "player", target.name(),
                                "amount", notifier.amount(amount),
                                "balance", notifier.amount(economy.balance(target, amount.currency()))));
                return result;
            }
            notifier.send(actor, result.errorOrThrow().messageKey(), Map.of("amount", notifier.amount(amount)));
            return result;
        }
        if (credit) {
            history.recordCredit(ownerId(target), amount, reason, clock.millis());
        } else {
            history.recordDebit(ownerId(target), amount, reason, clock.millis());
        }
        audit.adminMutation(actor, target, amount, reason);
        notify(actor, target, amount, feedback);
        return Result.ok();
    }

    private boolean settle(PlayerRef target, Money balance) {
        try {
            repository.upsertBalance(target, balance);
            return true;
        } catch (IllegalStateException notApplied) {
            return false;
        }
    }

    private Result<Unit, TransferError> notSet(PlayerRef actor, Money amount) {
        TransferError error = TransferError.PLAYER_OFFLINE;
        notifier.send(actor, error.messageKey(), Map.of("amount", notifier.amount(amount)));
        return Result.err(error);
    }

    private static String ownerId(PlayerRef owner) {
        return owner.uuid().toString();
    }

    private void recordNetChange(PlayerRef target, Money before, Money after, EconomyReason reason) {
        int sign = after.amount().compareTo(before.amount());
        if (sign == 0) {
            return;
        }
        Money delta = Money.of(
                after.currency(), after.amount().subtract(before.amount()).abs());
        if (sign > 0) {
            history.recordCredit(ownerId(target), delta, reason, clock.millis());
        } else {
            history.recordDebit(ownerId(target), delta, reason, clock.millis());
        }
    }

    private void notify(PlayerRef actor, PlayerRef target, Money amount, EconomyMessageKey feedback) {
        notifier.send(actor, feedback, Map.of("player", target.name(), "amount", notifier.amount(amount)));
    }

    private void validate(PlayerRef actor, PlayerRef target, Money amount) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(amount, "amount");
    }

    private void validateBulk(PlayerRef actor, Money amount) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(amount, "amount");
    }
}
