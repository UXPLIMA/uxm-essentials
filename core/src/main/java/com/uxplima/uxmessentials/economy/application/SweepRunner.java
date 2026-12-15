package com.uxplima.uxmessentials.economy.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import com.uxplima.uxmessentials.economy.application.port.AccountSweep;
import com.uxplima.uxmessentials.economy.application.port.AccountSweep.Step;
import com.uxplima.uxmessentials.economy.application.port.AccountSweep.Sweep;
import com.uxplima.uxmessentials.economy.application.port.AccountSweep.SweepOutcome;
import com.uxplima.uxmessentials.economy.application.port.AccountSweep.SweepStatus;
import com.uxplima.uxmessentials.economy.application.port.EconomyAudit;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.application.port.KnownPlayers;
import com.uxplima.uxmessentials.economy.application.port.ProviderLane;
import com.uxplima.uxmessentials.economy.application.port.TransactionHistory;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.EconomyReason;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.SweepKind;
import com.uxplima.uxmessentials.economy.domain.SweepMode;
import com.uxplima.uxmessentials.economy.domain.SweepScope;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.economy.domain.event.BalancesSwept;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.Nullable;

public final class SweepRunner {

    static final Duration RETRY_AFTER = Duration.ofMinutes(1);

    private static final int SHORT_ID = 8;

    private final AccountSweep sweeps;
    private final Paths paths;
    private final Scheduler scheduler;
    private final EconomyAudit audit;
    private final EconomyNotifier notifier;
    private final DomainEventPublisher events;
    private final Logger log;
    private final Clock clock;
    private final Set<String> running = ConcurrentHashMap.newKeySet();
    private final Set<String> toldPaused = ConcurrentHashMap.newKeySet();
    private final Map<String, SweepOutcome> unsettled = new ConcurrentHashMap<>();

    public SweepRunner(
            AccountSweep sweeps,
            Paths paths,
            Scheduler scheduler,
            EconomyAudit audit,
            EconomyNotifier notifier,
            DomainEventPublisher events,
            Logger log,
            Clock clock) {
        this.sweeps = Objects.requireNonNull(sweeps, "sweeps");
        this.paths = Objects.requireNonNull(paths, "paths");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.log = Objects.requireNonNull(log, "log");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public record Paths(
            Function<Currency, SweepMode> modes,
            EconomyProvider economy,
            TransactionHistory history,
            Function<Currency, ProviderLane> lanes,
            Runnable itemsQueued,
            DeferredGive giveNow,
            KnownPlayers knownPlayers) {

        public Paths {
            Objects.requireNonNull(giveNow, "giveNow");
            Objects.requireNonNull(modes, "modes");
            Objects.requireNonNull(economy, "economy");
            Objects.requireNonNull(history, "history");
            Objects.requireNonNull(lanes, "lanes");
            Objects.requireNonNull(itemsQueued, "itemsQueued");
            Objects.requireNonNull(knownPlayers, "knownPlayers");
        }
    }

    @FunctionalInterface
    public interface DeferredGive {

        DeliverSweptItems.OnlineGive giveNow(List<PlayerRef> online, Money amount, EconomyReason reason);
    }

    boolean deferred(Currency currency) {
        return paths.modes().apply(currency) == SweepMode.DEFERRED;
    }

    DeliverSweptItems.OnlineGive giveOnline(List<PlayerRef> online, Money amount, EconomyReason reason) {
        return paths.giveNow().giveNow(online, amount, reason);
    }

    @Nullable SweepOutcome start(SweepKind kind, SweepScope scope, Money amount, EconomyReason reason, PlayerRef actor) {
        SweepMode mode = paths.modes().apply(amount.currency());
        try {
            paths.knownPlayers().recordAll();
        } catch (RuntimeException failure) {
            log.error("event=economy_known_players_failed", failure);
        }
        AccountSweep.Opening opening;
        try {
            opening = sweeps.open(kind, scope, mode, amount, reason, actor, clock.millis());
        } catch (RuntimeException failure) {
            notifier.send(actor, EconomyMessageKey.ECO_ADMIN_BULK_FAILED, Map.of());
            throw failure;
        }
        return switch (opening) {
            case AccountSweep.Opened opened -> run(opened.sweep());
            case AccountSweep.Busy busy -> {
                SweepStatus existing = busy.existing();
                notifier.send(
                        actor,
                        EconomyMessageKey.ECO_ADMIN_BULK_RUNNING,
                        Map.of(
                                "id",
                                shortId(existing.id()),
                                "currency",
                                existing.currency(),
                                "state",
                                existing.state().name().toLowerCase(Locale.ROOT)));
                yield null;
            }
        };
    }

    public void resumeUnfinished() {
        for (Sweep sweep : sweeps.resumable()) {
            log.info(
                    "event=economy_sweep_resumed id={} kind={} mode={} currency={}",
                    sweep.id(),
                    sweep.kind(),
                    sweep.mode(),
                    sweep.amount().currency().id().value());
            run(sweep);
        }
    }

    List<SweepStatus> unfinished() {
        return sweeps.unfinished();
    }

    Optional<SweepStatus> cancel(PlayerRef by, String id) {
        Optional<SweepStatus> cancelled = sweeps.cancel(id, clock.millis());
        cancelled.ifPresent(status -> {
            toldPaused.remove(status.id());
            log.info(
                    "event=economy_sweep_cancelled id={} by={} changed={}",
                    status.id(),
                    by.name(),
                    status.total().changed());
        });
        return cancelled;
    }

    static String shortId(String id) {
        return id.length() <= SHORT_ID ? id : id.substring(0, SHORT_ID);
    }

    @Nullable SweepOutcome run(Sweep sweep) {
        if (!running.add(sweep.id())) {
            return null;
        }
        return runClaimed(sweep);
    }

    private @Nullable SweepOutcome runClaimed(Sweep sweep) {
        SweepOutcome sofar = SweepOutcome.none();
        try {
            while (true) {
                Step step;
                try {
                    settleLeftOver(sweep);
                    step = sweeps.advance(sweep);
                } catch (RuntimeException failure) {
                    paused(sweep, sofar, failure);
                    return null;
                }
                sofar = step.total();
                switch (step.progress()) {
                    case MORE -> {
                        if (!step.calls().isEmpty()) {
                            SweepOutcome done = callChunk(sweep, step.calls());
                            sofar = sofar.plus(done);
                            unsettled.put(sweep.id(), done);
                        }
                        if (sweep.mode() == SweepMode.DEFERRED
                                && !step.changedOwners().isEmpty()) {
                            handOverItems();
                        }
                    }
                    case FINISHED -> {
                        finished(sweep, step.total());
                        return step.total();
                    }
                    case ENDED -> {
                        toldPaused.remove(sweep.id());
                        return null;
                    }
                    case FAILED -> {
                        failed(sweep, step);
                        return null;
                    }
                    case BUSY -> {
                        scheduler.asyncAfter(RETRY_AFTER, () -> run(sweep));
                        return null;
                    }
                }
            }
        } finally {
            running.remove(sweep.id());
        }
    }

    private void settleLeftOver(Sweep sweep) {
        SweepOutcome left = unsettled.get(sweep.id());
        if (left != null) {
            sweeps.settle(sweep, left);
            unsettled.remove(sweep.id());
        }
    }

    private void handOverItems() {
        try {
            paths.itemsQueued().run();
        } catch (RuntimeException failure) {
            log.error("event=swept_items_handover_failed", failure);
        }
    }

    private SweepOutcome callChunk(Sweep sweep, List<PlayerRef> owners) {
        ProviderLane lane = paths.lanes().apply(sweep.amount().currency());
        List<Call> calls = lane.each(owners, owner -> call(sweep, owner), Call.NOT_RUN);
        int changed = 0;
        int skipped = 0;
        int uncertain = 0;
        for (int i = 0; i < calls.size(); i++) {
            Call call = calls.get(i);
            switch (call) {
                case CHANGED -> changed++;
                case SKIPPED -> skipped++;
                case UNCHANGED -> {}
                case FAILED, NOT_RUN -> {
                    uncertain++;
                    log.warn(
                            "event=economy_sweep_uncertain id={} owner={} name={} reason={}",
                            sweep.id(),
                            owners.get(i).uuid(),
                            owners.get(i).name(),
                            call == Call.NOT_RUN ? "not_called" : "call_failed");
                }
            }
        }
        return new SweepOutcome(changed, skipped, 0, uncertain);
    }

    private Call call(Sweep sweep, PlayerRef owner) {
        Money amount = sweep.amount();
        Currency currency = amount.currency();
        try {
            if (sweep.kind() == SweepKind.CREDIT) {
                return landed(paths.economy().credit(owner, amount), owner, amount, true, sweep.reason());
            }
            BigDecimal before;
            try {
                before = paths.economy().balance(owner, currency).amount();
            } catch (RuntimeException unknown) {
                log.warn(
                        "event=economy_sweep_balance_unknown id={} owner={} reason={}",
                        sweep.id(),
                        owner.uuid(),
                        unknown.toString());
                return Call.SKIPPED;
            }
            int sign = amount.amount().compareTo(before);
            if (sign == 0) {
                return Call.UNCHANGED;
            }
            Money delta = Money.of(currency, amount.amount().subtract(before).abs());
            return sign > 0
                    ? landed(paths.economy().credit(owner, delta), owner, delta, true, sweep.reason())
                    : landed(paths.economy().debit(owner, delta), owner, delta, false, sweep.reason());
        } catch (RuntimeException failure) {
            log.error("event=economy_sweep_call_failed id=" + sweep.id() + " owner=" + owner.uuid(), failure);
            return Call.FAILED;
        }
    }

    private Call landed(
            Result<Unit, TransferError> result, PlayerRef owner, Money moved, boolean credit, EconomyReason reason) {
        if (result.isErr()) {
            return Call.SKIPPED;
        }
        String ownerId = owner.uuid().toString();
        if (credit) {
            paths.history().recordCredit(ownerId, moved, reason, clock.millis());
        } else {
            paths.history().recordDebit(ownerId, moved, reason, clock.millis());
        }
        return Call.CHANGED;
    }

    private enum Call {
        CHANGED,
        UNCHANGED,
        SKIPPED,
        FAILED,
        NOT_RUN
    }

    private void paused(Sweep sweep, SweepOutcome sofar, RuntimeException failure) {
        log.error("event=economy_sweep_paused id=" + sweep.id() + " changed=" + sofar.changed(), failure);
        try {
            sweeps.pause(sweep, describe(failure));
        } catch (RuntimeException unrecorded) {
            // ignored
        }
        if (toldPaused.add(sweep.id())) {
            notifier.send(
                    sweep.actor(),
                    EconomyMessageKey.ECO_ADMIN_BULK_PAUSED,
                    Map.of("count", Integer.toString(sofar.changed())));
        }
        scheduler.asyncAfter(RETRY_AFTER, () -> run(sweep));
    }

    private void failed(Sweep sweep, Step step) {
        toldPaused.remove(sweep.id());
        SweepOutcome total = step.total();
        log.error(
                "event=economy_sweep_failed id=" + sweep.id() + " changed=" + total.changed() + " error="
                        + step.error(),
                new IllegalStateException("sweep " + sweep.id() + " refused by the database"));
        audit.bulkMutation(sweep.actor(), sweep.amount(), total.changed(), sweep.reason());
        notifier.send(
                sweep.actor(),
                EconomyMessageKey.ECO_ADMIN_BULK_HALTED,
                Map.of("count", Integer.toString(total.changed())));
    }

    private static String describe(Throwable failure) {
        Throwable root = failure;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage();
        return root.getClass().getSimpleName() + (message == null ? "" : ": " + message);
    }

    private void finished(Sweep sweep, SweepOutcome total) {
        toldPaused.remove(sweep.id());
        PlayerRef actor = sweep.actor();
        Money amount = sweep.amount();
        audit.bulkMutation(actor, amount, total.changed(), sweep.reason());
        String count = Integer.toString(total.changed());
        boolean items = sweep.mode() == SweepMode.DEFERRED;
        if (sweep.kind() == SweepKind.CREDIT) {
            notifier.send(
                    actor,
                    items ? EconomyMessageKey.ECO_ADMIN_GIVEALL_ITEMS : EconomyMessageKey.ECO_ADMIN_GIVEALL,
                    Map.of("count", count, "amount", notifier.amount(amount)));
            if (total.skipped() > 0) {
                notifier.send(
                        actor,
                        EconomyMessageKey.ECO_ADMIN_GIVEALL_CAPPED,
                        Map.of("count", Integer.toString(total.skipped())));
            }
        } else {
            notifier.send(
                    actor,
                    items ? EconomyMessageKey.ECO_ADMIN_RESETALL_ITEMS : EconomyMessageKey.ECO_ADMIN_RESETALL,
                    Map.of("count", count, "amount", notifier.amount(amount)));
        }
        if (total.gone() > 0) {
            notifier.send(
                    actor, EconomyMessageKey.ECO_ADMIN_BULK_GONE, Map.of("count", Integer.toString(total.gone())));
        }
        if (total.uncertain() > 0) {
            notifier.send(
                    actor,
                    EconomyMessageKey.ECO_ADMIN_BULK_UNCERTAIN,
                    Map.of("count", Integer.toString(total.uncertain())));
        }
        events.publish(new BalancesSwept(
                sweep.id(),
                sweep.kind(),
                sweep.scope(),
                amount,
                total.changed(),
                total.skipped(),
                actor,
                clock.instant()));
    }
}
