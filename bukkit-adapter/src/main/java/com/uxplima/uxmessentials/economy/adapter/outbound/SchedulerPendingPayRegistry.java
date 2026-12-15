package com.uxplima.uxmessentials.economy.adapter.outbound;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.economy.application.port.PendingPayRegistry;
import com.uxplima.uxmessentials.economy.domain.PendingPay;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SchedulerPendingPayRegistry implements PendingPayRegistry {

    private final Map<UUID, PendingPay> slots = new ConcurrentHashMap<>();
    private final Scheduler scheduler;
    private final Logger log;
    private final Duration timeout;

    private final Consumer<PlayerRef> onExpired;

    public SchedulerPendingPayRegistry(
            Scheduler scheduler, Logger log, Duration timeout, Consumer<PlayerRef> onExpired) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.timeout = Objects.requireNonNull(timeout, "timeout");
        this.onExpired = Objects.requireNonNull(onExpired, "onExpired");
        if (timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("confirm timeout must be positive: " + timeout);
        }
    }

    @Override
    public void stage(PendingPay pending) {
        Objects.requireNonNull(pending, "pending");
        UUID payer = pending.payer().uuid();
        slots.put(payer, pending);
        scheduler.asyncAfter(timeout, () -> expire(payer, pending));
    }

    @Override
    public Optional<PendingPay> peek(PlayerRef payer) {
        return Optional.ofNullable(
                slots.get(Objects.requireNonNull(payer, "payer").uuid()));
    }

    @Override
    public Optional<PendingPay> take(PlayerRef payer) {
        return Optional.ofNullable(
                slots.remove(Objects.requireNonNull(payer, "payer").uuid()));
    }

    @Override
    public void clear(PlayerRef payer) {
        slots.remove(Objects.requireNonNull(payer, "payer").uuid());
    }

    private void expire(UUID payer, PendingPay staged) {
        if (slots.remove(payer, staged)) {
            log.info(
                    "event=economy_pay_confirm_expired payer={} target={}",
                    payer,
                    staged.target().uuid());
            onExpired.accept(staged.payer());
        }
    }
}
