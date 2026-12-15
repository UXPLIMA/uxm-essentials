package com.uxplima.uxmessentials.shared.application.teleport;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.Nullable;

public final class PaidTeleports {

    private final Scheduler scheduler;
    private final Logger log;
    private final Set<Settlement> open = ConcurrentHashMap.newKeySet();

    public PaidTeleports(Scheduler scheduler, Logger log) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
    }

    public static String subject(String kind, String target, PlayerRef payer, BigDecimal amount, String currencyId) {
        return "kind=" + kind + " target=" + target + " player=" + payer.uuid() + " name=" + payer.name() + " amount="
                + amount.toPlainString() + " currency=" + currencyId;
    }

    public Settlement open(String subject, BooleanSupplier refund, Runnable refunded) {
        return open(subject, () -> true, refund, refunded);
    }

    public Settlement open(String subject, BooleanSupplier keep, BooleanSupplier refund, Runnable refunded) {
        Settlement settlement = new Settlement(
                Objects.requireNonNull(subject, "subject"),
                Objects.requireNonNull(keep, "keep"),
                Objects.requireNonNull(refund, "refund"),
                Objects.requireNonNull(refunded, "refunded"));
        open.add(settlement);
        var ignored = settlement.outcome.whenComplete(settlement::ended);
        return settlement;
    }

    public void close() {
        for (Settlement pending : List.copyOf(open)) {
            if (open.remove(pending)) {
                log.error(
                        "event=paid_teleport_unsettled " + pending.subject + " outcome=charge_kept",
                        new IllegalStateException("the module stopped before the teleport ended"));
            }
        }
    }

    private void afterOutcome(Settlement settled, TeleportOutcome ended) {
        if (!ended.landed()) {
            giveBack(settled, "outcome=" + ended.name().toLowerCase(Locale.ROOT));
            return;
        }
        boolean kept;
        try {
            kept = settled.keep.getAsBoolean();
        } catch (RuntimeException keepFailure) {
            log.error("event=paid_teleport_settle_threw " + settled.subject + " outcome=player_refunded", keepFailure);
            giveBack(settled, "outcome=landed_unsettled");
            return;
        }
        if (!kept) {
            log.warn("event=paid_teleport_settle_failed {} outcome=player_refunded", settled.subject);
            giveBack(settled, "outcome=landed_unsettled");
        }
    }

    private void giveBack(Settlement settled, String why) {
        String line = "event=paid_teleport_refund_failed " + settled.subject + " " + why;
        try {
            if (!settled.refund.getAsBoolean()) {
                log.error(line, new IllegalStateException("refund rejected"));
                return;
            }
        } catch (RuntimeException refundFailure) {
            log.error(line, refundFailure);
            return;
        }
        try {
            settled.refunded.run();
        } catch (RuntimeException noticeFailure) {
            log.warn(
                    "event=paid_teleport_refund_notice_failed {} reason={}", settled.subject, noticeFailure.toString());
        }
    }

    private void offTick(String subject, Runnable task) {
        try {
            scheduler.async(() -> {
                try {
                    task.run();
                } catch (RuntimeException settleFailure) {
                    log.error("event=paid_teleport_settle_threw " + subject, settleFailure);
                }
            });
        } catch (RuntimeException refused) {
            log.error("event=paid_teleport_settle_refused " + subject, refused);
        }
    }

    private static Throwable orUnknown(@Nullable Throwable failure) {
        return failure != null ? failure : new IllegalStateException("the teleport completed without an outcome");
    }

    public final class Settlement {

        private final String subject;
        private final BooleanSupplier keep;
        private final BooleanSupplier refund;
        private final Runnable refunded;
        private final CompletableFuture<TeleportOutcome> outcome = new CompletableFuture<>();

        private Settlement(String subject, BooleanSupplier keep, BooleanSupplier refund, Runnable refunded) {
            this.subject = subject;
            this.keep = keep;
            this.refund = refund;
            this.refunded = refunded;
        }

        public void follow(CompletionStage<TeleportOutcome> teleport) {
            Objects.requireNonNull(teleport, "teleport");
            var ignored = teleport.whenComplete((ended, failure) -> {
                if (ended != null) {
                    outcome.complete(ended);
                } else {
                    outcome.completeExceptionally(orUnknown(failure));
                }
            });
        }

        public void refuse() {
            outcome.complete(TeleportOutcome.REFUSED);
        }

        private void ended(@Nullable TeleportOutcome ended, @Nullable Throwable failure) {
            if (!open.remove(this)) {
                return;
            }
            if (ended == null) {
                log.error(
                        "event=paid_teleport_outcome_unknown " + subject + " outcome=charge_kept", orUnknown(failure));
                return;
            }
            offTick(subject, () -> afterOutcome(this, ended));
        }
    }
}
