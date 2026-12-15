package com.uxplima.uxmessentials.teleport.application;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.ledger.CooldownScope;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns.CooldownKind;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.DomainGate;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Warmups;
import com.uxplima.uxmessentials.shared.application.port.Warmups.CancelCause;
import com.uxplima.uxmessentials.shared.application.port.Warmups.WarmupHandle;
import com.uxplima.uxmessentials.shared.application.port.Warmups.WarmupKind;
import com.uxplima.uxmessentials.shared.application.teleport.TeleportOutcome;
import com.uxplima.uxmessentials.shared.domain.OwnCooldown;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.port.ArrivalGrace;
import com.uxplima.uxmessentials.teleport.application.port.CombatGate;
import com.uxplima.uxmessentials.teleport.application.port.JailGate;
import com.uxplima.uxmessentials.teleport.application.port.TeleportExecutor;
import com.uxplima.uxmessentials.teleport.application.port.TeleportFee;
import com.uxplima.uxmessentials.teleport.domain.CooldownStartPhase;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.TeleportError;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmessentials.teleport.domain.WarmupCancelReason;
import com.uxplima.uxmessentials.teleport.domain.event.PlayerTeleporting;
import com.uxplima.uxmessentials.teleport.domain.event.WarmupCancelled;
import org.jspecify.annotations.Nullable;

public final class TeleportEngine {

    private static final String FEATURE = "tp";

    private static final String RTP_FEATURE = "rtp";

    private final Cooldowns cooldowns;
    private final Warmups warmups;
    private final TeleportExecutor executor;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final DomainGate gate;
    private final TeleportSettings settings;
    private final JailGate jail;
    private final CombatGate combat;
    private final TeleportFee fee;
    private final ArrivalGrace grace;
    private final Logger log;

    public TeleportEngine(
            Cooldowns cooldowns,
            Warmups warmups,
            TeleportExecutor executor,
            Notifier notifier,
            DomainEventPublisher events,
            TeleportSettings settings,
            JailGate jail) {
        this(cooldowns, warmups, executor, notifier, events, settings, jail, CombatGate.NEVER);
    }

    public TeleportEngine(
            Cooldowns cooldowns,
            Warmups warmups,
            TeleportExecutor executor,
            Notifier notifier,
            DomainEventPublisher events,
            TeleportSettings settings,
            JailGate jail,
            CombatGate combat) {
        this(
                cooldowns,
                warmups,
                executor,
                notifier,
                events,
                settings,
                jail,
                combat,
                TeleportFee.FREE,
                ArrivalGrace.NONE);
    }

    public TeleportEngine(
            Cooldowns cooldowns,
            Warmups warmups,
            TeleportExecutor executor,
            Notifier notifier,
            DomainEventPublisher events,
            TeleportSettings settings,
            JailGate jail,
            TeleportFee fee,
            ArrivalGrace grace) {
        this(cooldowns, warmups, executor, notifier, events, settings, jail, CombatGate.NEVER, fee, grace);
    }

    public TeleportEngine(
            Cooldowns cooldowns,
            Warmups warmups,
            TeleportExecutor executor,
            Notifier notifier,
            DomainEventPublisher events,
            TeleportSettings settings,
            JailGate jail,
            CombatGate combat,
            TeleportFee fee,
            ArrivalGrace grace) {
        this(
                cooldowns,
                warmups,
                executor,
                notifier,
                events,
                settings,
                jail,
                combat,
                fee,
                grace,
                DomainGate.allowAll(),
                new SilentLog());
    }

    public TeleportEngine(
            Cooldowns cooldowns,
            Warmups warmups,
            TeleportExecutor executor,
            Notifier notifier,
            DomainEventPublisher events,
            TeleportSettings settings,
            JailGate jail,
            CombatGate combat,
            TeleportFee fee,
            ArrivalGrace grace,
            DomainGate gate,
            Logger log) {
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.warmups = Objects.requireNonNull(warmups, "warmups");
        this.executor = Objects.requireNonNull(executor, "executor");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.jail = Objects.requireNonNull(jail, "jail");
        this.combat = Objects.requireNonNull(combat, "combat");
        this.fee = Objects.requireNonNull(fee, "fee");
        this.grace = Objects.requireNonNull(grace, "grace");
        this.gate = Objects.requireNonNull(gate, "gate");
        this.log = Objects.requireNonNull(log, "log");
    }

    public Result<Unit, TeleportError> launch(PlayerRef mover, Destination destination, TeleportKind kind) {
        return launch(mover, destination, kind, ended -> {});
    }

    public Result<Unit, TeleportError> launch(
            PlayerRef mover, Destination destination, TeleportKind kind, Consumer<TeleportOutcome> outcome) {
        Objects.requireNonNull(mover, "mover");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(outcome, "outcome");
        OneOutcome reported = new OneOutcome(outcome, log);
        WarmupHandle handle;
        try {
            Result<Unit, TeleportError> admitted = preGate(mover, destination, kind);
            if (admitted.isErr()) {
                reported.report(TeleportOutcome.REFUSED);
                return admitted;
            }
            handle = beginGatedWarmup(mover, destination, kind, reported);
        } catch (RuntimeException failure) {
            reported.report(TeleportOutcome.REFUSED);
            throw failure;
        }
        if (handle.isCancelled()) {
            return Result.err(TeleportError.VETOED);
        }
        return Result.ok();
    }

    public Result<Unit, TeleportError> gateHop(PlayerRef mover, Destination destination, TeleportKind kind) {
        Objects.requireNonNull(mover, "mover");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(kind, "kind");
        return preGate(mover, destination, kind);
    }

    public Result<Unit, TeleportError> gateAcceptedRequest(PlayerRef mover) {
        Objects.requireNonNull(mover, "mover");
        Optional<TeleportError> held = heldInPlace(mover);
        if (held.isPresent()) {
            return Result.err(held.get());
        }
        if (combat.isTagged(mover)) {
            notifier.send(mover, TeleportMessageKey.COMBAT_TAGGED);
            return Result.err(TeleportError.COMBAT_TAGGED);
        }
        return Result.ok();
    }

    private Optional<TeleportError> heldInPlace(PlayerRef mover) {
        if (jail.isJailed(mover)) {
            notifier.send(mover, TeleportMessageKey.JAILED);
            return Optional.of(TeleportError.JAILED);
        }
        if (jail.isFrozen(mover)) {
            notifier.send(mover, TeleportMessageKey.FROZEN);
            return Optional.of(TeleportError.FROZEN);
        }
        return Optional.empty();
    }

    private Result<Unit, TeleportError> preGate(PlayerRef mover, Destination destination, TeleportKind kind) {
        Optional<TeleportError> held = heldInPlace(mover);
        if (held.isPresent()) {
            return Result.err(held.get());
        }
        if (combat.isTagged(mover)) {
            notifier.send(mover, TeleportMessageKey.COMBAT_TAGGED);
            return Result.err(TeleportError.COMBAT_TAGGED);
        }
        Result<Unit, Duration> waiting = cooldowns.check(mover, cooldownKind(kind, destination));
        if (waiting.isErr()) {
            notifyCooldown(mover, waiting.errorOrThrow());
            return Result.err(TeleportError.ON_COOLDOWN);
        }
        return Result.ok();
    }

    public WarmupHandle beginGatedWarmup(PlayerRef mover, Destination destination, TeleportKind kind) {
        return beginGatedWarmup(mover, destination, kind, OneOutcome.unheard());
    }

    private WarmupHandle beginGatedWarmup(
            PlayerRef mover, Destination destination, TeleportKind kind, OneOutcome reported) {
        return beginWarmup(
                mover, destination, kind, () -> hopAfterWarmup(mover, destination, kind, reported), reported);
    }

    private void hopAfterWarmup(PlayerRef mover, Destination destination, TeleportKind kind, OneOutcome reported) {
        try {
            executor.teleport(
                    mover,
                    destination,
                    kind,
                    () -> {
                        reported.report(TeleportOutcome.LANDED);
                        stampLanding(mover, destination, kind);
                    },
                    () -> reported.report(TeleportOutcome.MISSED));
        } catch (RuntimeException failure) {
            log.error("teleport of " + mover.name() + " failed after its warmup", failure);
            reported.report(TeleportOutcome.MISSED);
        }
    }

    public WarmupHandle beginHopWarmup(PlayerRef mover, TeleportKind kind, Runnable onComplete) {
        Objects.requireNonNull(mover, "mover");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(onComplete, "onComplete");
        WarmupKind warmupKind = new WarmupKind(FEATURE, settings.defaultWarmupSeconds());
        return startWarmup(mover, warmupKind, kind, onComplete, OneOutcome.unheard());
    }

    private static void nothingToUndo() {}

    private static void noPostArrival() {}

    public Result<Unit, TeleportError> gateRandom(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Optional<TeleportError> held = heldInPlace(who);
        if (held.isPresent()) {
            return Result.err(held.get());
        }
        if (combat.isTagged(who)) {
            notifier.send(who, TeleportMessageKey.COMBAT_TAGGED);
            return Result.err(TeleportError.COMBAT_TAGGED);
        }
        Result<Unit, Duration> waiting = cooldowns.check(who, randomCooldownKind());
        if (waiting.isErr()) {
            notifyCooldown(who, waiting.errorOrThrow());
            return Result.err(TeleportError.ON_COOLDOWN);
        }
        BigDecimal cost = settings.rtpCost();
        if (cost.signum() > 0 && !fee.canAfford(who, cost)) {
            notifier.send(who, TeleportMessageKey.RTP_CANT_AFFORD, price(cost));
            return Result.err(TeleportError.RTP_CANT_AFFORD);
        }
        return Result.ok();
    }

    public void launchRandom(PlayerRef who, Destination destination) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(destination, "destination");
        beginWarmup(who, destination, TeleportKind.RANDOM, () -> chargeThenHop(who, destination), OneOutcome.unheard());
    }

    public void arriveRandomImmediately(PlayerRef who, Destination destination) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(destination, "destination");
        executor.relocate(who, destination, TeleportKind.RANDOM, () -> grace.applyOnArrival(who));
    }

    public void relocateImmediately(PlayerRef who, Destination destination) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(destination, "destination");
        executor.relocate(who, destination, TeleportKind.RESPAWN, () -> grace.applyOnArrival(who));
    }

    public Result<Unit, TeleportError> arriveImmediately(
            PlayerRef mover, Destination destination, TeleportKind kind, Runnable onLanded, Runnable onFailed) {
        Objects.requireNonNull(mover, "mover");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(onLanded, "onLanded");
        Objects.requireNonNull(onFailed, "onFailed");
        Optional<TeleportError> held = heldInPlace(mover);
        if (held.isPresent()) {
            return Result.err(held.get());
        }
        if (combat.isTagged(mover)) {
            notifier.send(mover, TeleportMessageKey.COMBAT_TAGGED);
            return Result.err(TeleportError.COMBAT_TAGGED);
        }
        if (!gate.allows(new PlayerTeleporting(mover, kind, destination.position()))) {
            notifier.send(mover, TeleportError.VETOED.messageKey());
            return Result.err(TeleportError.VETOED);
        }
        try {
            startClock(mover, destination, kind);
        } catch (RuntimeException stampFailure) {
            log.error("cooldown stamp for the cross-server hop of " + mover.name() + " failed", stampFailure);
        }
        executor.teleport(mover, destination, kind, () -> landArrival(mover, destination, kind, onLanded), onFailed);
        return Result.ok();
    }

    private void landArrival(PlayerRef mover, Destination destination, TeleportKind kind, Runnable onLanded) {
        try {
            onLanded(mover, destination, kind, TeleportEngine::noPostArrival);
        } catch (RuntimeException stampFailure) {
            log.error("cooldown stamp for the cross-server arrival of " + mover.name() + " failed", stampFailure);
        }
        onLanded.run();
    }

    private void chargeThenHop(PlayerRef who, Destination destination) {
        BigDecimal cost = settings.rtpCost();
        if (cost.signum() <= 0) {
            hop(who, destination, TeleportKind.RANDOM, () -> grace.applyOnArrival(who), TeleportEngine::nothingToUndo);
            return;
        }
        PaidHop paid = new PaidHop(who, destination, cost);
        CompletionStage<Result<Unit, TeleportError>> charge;
        try {
            charge = fee.charge(who, cost);
        } catch (RuntimeException chargeFailure) {
            paid.afterCharge(null, chargeFailure);
            return;
        }
        var ignored = charge.whenComplete(paid::afterCharge);
    }

    private Map<String, String> price(BigDecimal cost) {
        return Map.of("cost", fee.format(cost));
    }

    private void refund(PlayerRef who, BigDecimal cost) {
        CompletionStage<Result<Unit, TeleportError>> refund;
        try {
            refund = fee.refund(who, cost);
        } catch (RuntimeException refundFailure) {
            afterRefund(who, cost, null, refundFailure);
            return;
        }
        var ignored = refund.whenComplete((refunded, refundFailure) -> afterRefund(who, cost, refunded, refundFailure));
    }

    private void afterRefund(
            PlayerRef who,
            BigDecimal cost,
            @Nullable Result<Unit, TeleportError> refunded,
            @Nullable Throwable refundFailure) {
        try {
            if (refunded == null) {
                log.error(
                        "rtp refund of " + cost.toPlainString() + " for " + who.name() + " did not complete",
                        orUnknown(refundFailure));
                notifier.send(who, TeleportError.RTP_REFUND_FAILED.messageKey(), price(cost));
                return;
            }
            notifier.send(
                    who,
                    refunded.isOk()
                            ? TeleportMessageKey.RTP_REFUNDED
                            : refunded.errorOrThrow().messageKey(),
                    price(cost));
        } catch (RuntimeException noticeFailure) {
            log.error("rtp refund notice for " + who.name() + " could not be sent", noticeFailure);
        }
    }

    private static Throwable orUnknown(@Nullable Throwable failure) {
        return failure != null ? failure : new IllegalStateException("the fee port completed without an outcome");
    }

    private final class PaidHop {

        private enum State {
            UNCHARGED,
            OWED,
            SETTLED
        }

        private final PlayerRef who;
        private final Destination destination;
        private final BigDecimal cost;
        private final AtomicReference<State> state = new AtomicReference<>(State.UNCHARGED);

        PaidHop(PlayerRef who, Destination destination, BigDecimal cost) {
            this.who = who;
            this.destination = destination;
            this.cost = cost;
        }

        void afterCharge(@Nullable Result<Unit, TeleportError> charged, @Nullable Throwable chargeFailure) {
            try {
                if (charged == null) {
                    log.error(
                            "rtp charge of " + cost.toPlainString() + " for " + who.name() + " did not complete",
                            orUnknown(chargeFailure));
                    notifier.send(who, TeleportError.RTP_CHARGE_FAILED.messageKey(), price(cost));
                    return;
                }
                if (charged.isErr()) {
                    notifier.send(who, charged.errorOrThrow().messageKey(), price(cost));
                    return;
                }
                state.set(State.OWED);
                executor.teleport(
                        who,
                        destination,
                        TeleportKind.RANDOM,
                        () -> {
                            state.set(State.SETTLED);
                            onLanded(who, destination, TeleportKind.RANDOM, () -> grace.applyOnArrival(who));
                        },
                        this::missed);
            } catch (RuntimeException failure) {
                log.error("rtp for " + who.name() + " failed after the charge", failure);
                missed();
            }
        }

        void missed() {
            if (state.compareAndSet(State.OWED, State.SETTLED)) {
                refund(who, cost);
            }
        }
    }

    private static final class OneOutcome {

        private final Consumer<TeleportOutcome> listener;
        private final Logger log;
        private final AtomicBoolean reported = new AtomicBoolean();

        OneOutcome(Consumer<TeleportOutcome> listener, Logger log) {
            this.listener = listener;
            this.log = log;
        }

        static OneOutcome unheard() {
            return new OneOutcome(ended -> {}, new SilentLog());
        }

        void report(TeleportOutcome outcome) {
            if (!reported.compareAndSet(false, true)) {
                return;
            }
            try {
                listener.accept(outcome);
            } catch (RuntimeException listenerFailure) {
                log.error("teleport outcome " + outcome + " could not be reported", listenerFailure);
            }
        }
    }

    private static final class SilentLog implements Logger {

        @Override
        public void info(String message, Object... args) {}

        @Override
        public void warn(String message, Object... args) {}

        @Override
        public void error(String message, Throwable cause) {}

        @Override
        public void debug(String message, Object... args) {}
    }

    private WarmupHandle beginWarmup(
            PlayerRef mover, Destination destination, TeleportKind kind, Runnable onComplete, OneOutcome reported) {
        if (!gate.allows(new PlayerTeleporting(mover, kind, destination.position()))) {
            try {
                notifier.send(mover, TeleportError.VETOED.messageKey());
            } finally {
                reported.report(TeleportOutcome.REFUSED);
            }
            return new Warmups.RefusedWarmup();
        }
        try {
            startClock(mover, destination, kind);
        } catch (RuntimeException stampFailure) {
            log.error("cooldown stamp for the teleport of " + mover.name() + " failed", stampFailure);
        }
        long seconds =
                destination.warmupOverride().map(Duration::toSeconds).orElseGet(() -> settings.defaultWarmupSeconds());
        WarmupKind warmupKind = new WarmupKind(FEATURE, seconds);
        return startWarmup(mover, warmupKind, kind, onComplete, reported);
    }

    private WarmupHandle startWarmup(
            PlayerRef mover, WarmupKind warmupKind, TeleportKind kind, Runnable onComplete, OneOutcome reported) {
        return warmups.begin(
                mover,
                warmupKind,
                onComplete,
                (CancelCause cause) ->
                        onWarmupCancelled(mover, kind, reasonOf(cause), reported, TeleportOutcome.CANCELLED),
                () -> onWarmupCancelled(
                        mover, kind, WarmupCancelReason.SUPERSEDED, reported, TeleportOutcome.SUPERSEDED));
    }

    private static WarmupCancelReason reasonOf(CancelCause cause) {
        return switch (cause) {
            case MOVED -> WarmupCancelReason.MOVED;
            case ROTATED -> WarmupCancelReason.ROTATED;
            case DAMAGED -> WarmupCancelReason.DAMAGED;
            case INTERACTED -> WarmupCancelReason.INTERACTED;
            case QUIT -> WarmupCancelReason.QUIT;
            case ABORTED -> WarmupCancelReason.ABORTED;
        };
    }

    private static TeleportMessageKey noticeOf(WarmupCancelReason reason) {
        return switch (reason) {
            case MOVED -> TeleportMessageKey.WARMUP_CANCELLED;
            case ROTATED -> TeleportMessageKey.WARMUP_ROTATED;
            case DAMAGED -> TeleportMessageKey.WARMUP_DAMAGED;
            case INTERACTED -> TeleportMessageKey.WARMUP_INTERACTED;
            case QUIT -> TeleportMessageKey.WARMUP_QUIT;
            case SUPERSEDED -> TeleportMessageKey.WARMUP_REPLACED;
            case ABORTED -> TeleportMessageKey.WARMUP_ABORTED;
        };
    }

    private void hop(
            PlayerRef mover, Destination destination, TeleportKind kind, Runnable postArrival, Runnable onFailed) {
        executor.teleport(mover, destination, kind, () -> onLanded(mover, destination, kind, postArrival), onFailed);
    }

    private void stampLanding(PlayerRef mover, Destination destination, TeleportKind kind) {
        try {
            onLanded(mover, destination, kind, TeleportEngine::noPostArrival);
        } catch (RuntimeException stampFailure) {
            log.error("cooldown stamp for the landing of " + mover.name() + " failed", stampFailure);
        }
    }

    private void onLanded(PlayerRef mover, Destination destination, TeleportKind kind, Runnable postArrival) {
        if (settings.cooldownStartPhase() == CooldownStartPhase.TELEPORT) {
            cooldowns.stamp(mover, cooldownKind(kind, destination));
        }
        postArrival.run();
    }

    private void startClock(PlayerRef mover, Destination destination, TeleportKind kind) {
        if (settings.cooldownStartPhase() != CooldownStartPhase.TELEPORT && kind != TeleportKind.REQUEST) {
            cooldowns.stamp(mover, cooldownKind(kind, destination));
        }
    }

    private void onWarmupCancelled(
            PlayerRef mover, TeleportKind kind, WarmupCancelReason reason, OneOutcome reported, TeleportOutcome ended) {
        try {
            notifier.send(mover, noticeOf(reason));
            events.publish(new WarmupCancelled(mover, kind, reason));
        } finally {
            reported.report(ended);
        }
    }

    public void stampForPhase(PlayerRef mover, CooldownStartPhase atPhase) {
        if (settings.cooldownStartPhase() == atPhase && atPhase != CooldownStartPhase.TELEPORT) {
            cooldowns.stamp(
                    mover,
                    cooldownKind(
                            TeleportKind.REQUEST,
                            Destination.at(new Position(new WorldRef(UUID.randomUUID(), "world"), 0, 0, 0, 0f, 0f))));
        }
    }

    private void notifyCooldown(PlayerRef mover, Duration remaining) {
        long seconds = Math.max(1, remaining.toSeconds());
        notifier.send(mover, TeleportMessageKey.COOLDOWN_ACTIVE, Map.of("seconds", Long.toString(seconds)));
    }

    private CooldownKind cooldownKind(TeleportKind kind, Destination destination) {
        Optional<OwnCooldown> own = destination.ownCooldown();
        if (kind == TeleportKind.RANDOM && own.isEmpty()) {
            return randomCooldownKind();
        }
        if (own.isPresent()) {
            return CooldownKind.scoped(
                    FEATURE,
                    FEATURE + "." + CooldownScope.distinct(own.get().clock()),
                    own.get().length().toSeconds(),
                    mapPhase(settings.cooldownStartPhase()));
        }
        long override = settings.verbCooldownOverrideSeconds(kind);
        Cooldowns.CooldownStartPhase phase = mapPhase(settings.cooldownStartPhase());
        if (override < 0) {
            return new CooldownKind(FEATURE, settings.defaultCooldownSeconds(), phase);
        }
        return CooldownKind.scoped(FEATURE, FEATURE + "." + verbScope(kind), override, phase);
    }

    private CooldownKind randomCooldownKind() {
        long override = settings.verbCooldownOverrideSeconds(TeleportKind.RANDOM);
        long defaultSeconds = override < 0 ? settings.defaultCooldownSeconds() : override;
        return new CooldownKind(RTP_FEATURE, defaultSeconds, mapPhase(settings.cooldownStartPhase()));
    }

    private static String verbScope(TeleportKind kind) {
        return kind.name().toLowerCase(java.util.Locale.ROOT);
    }

    private static Cooldowns.CooldownStartPhase mapPhase(CooldownStartPhase phase) {
        return switch (phase) {
            case REQUEST -> Cooldowns.CooldownStartPhase.REQUEST;
            case ACCEPT -> Cooldowns.CooldownStartPhase.ACCEPT;
            case TELEPORT -> Cooldowns.CooldownStartPhase.TELEPORT;
        };
    }
}
