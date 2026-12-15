package com.uxplima.uxmessentials.trade.adapter.outbound;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BoundedAwait;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.application.port.TradeExperience;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitTradeExperience implements TradeExperience {

    private static final Duration HOP_TIMEOUT = Duration.ofSeconds(2);

    private final Server server;
    private final Scheduler scheduler;
    private final Logger log;
    private final AtomicBoolean warned = new AtomicBoolean();

    public BukkitTradeExperience(Server server, Scheduler scheduler, Logger log) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public long available(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return onOwnerThread(who, () -> readAvailable(who), 0L);
    }

    private long readAvailable(PlayerRef who) {
        Player player = server.getPlayer(who.uuid());
        return player == null ? 0L : readTotal(player);
    }

    @Override
    public boolean withdraw(PlayerRef who, long points) {
        Objects.requireNonNull(who, "who");
        if (points <= 0) {
            return true;
        }
        return onOwnerThreadFlag(who, () -> applyWithdraw(who, points));
    }

    private boolean applyWithdraw(PlayerRef who, long points) {
        Player player = server.getPlayer(who.uuid());
        if (player == null) {
            return false;
        }
        int total = readTotal(player);
        if (total < points) {
            return false;
        }
        applyTotal(player, total - (int) points);
        return true;
    }

    @Override
    public void deposit(PlayerRef who, long points) {
        Objects.requireNonNull(who, "who");
        if (points <= 0) {
            return;
        }
        onOwnerThreadFlag(who, () -> applyDeposit(who, points));
    }

    private boolean applyDeposit(PlayerRef who, long points) {
        Player player = server.getPlayer(who.uuid());
        if (player == null) {
            return false;
        }
        applyTotal(player, readTotal(player) + (int) points);
        return true;
    }

    private <T> T onOwnerThread(PlayerRef owner, Supplier<T> work, T offline) {
        if (scheduler.ownsEntity(owner)) {
            return work.get();
        }
        CompletableFuture<T> hop = new CompletableFuture<>();
        scheduler.onEntity(owner, () -> hop.complete(work.get()), () -> hop.complete(offline));
        try {
            return BoundedAwait.get(hop, HOP_TIMEOUT, "trade experience hop");
        } catch (IllegalStateException stalled) {
            if (warned.compareAndSet(false, true)) {
                log.warn("event=trade_experience_hop_failed reason=hop_timeout");
            }
            return offline;
        }
    }

    private boolean onOwnerThreadFlag(PlayerRef owner, BooleanSupplier work) {
        return onOwnerThread(owner, work::getAsBoolean, Boolean.FALSE);
    }

    private static int readTotal(Player player) {
        int level = player.getLevel();
        int total = 0;
        for (int l = 0; l < level; l++) {
            total += expToNext(l);
        }
        return total + Math.round(player.getExp() * expToNext(level));
    }

    private static void applyTotal(Player player, int total) {
        int remaining = Math.max(0, total);
        int level = 0;
        while (level < 1_000_000 && remaining >= expToNext(level)) {
            remaining -= expToNext(level);
            level++;
        }
        player.setLevel(level);
        player.setExp((float) remaining / expToNext(level));
    }

    private static int expToNext(int level) {
        if (level >= 31) {
            return 9 * level - 158;
        }
        if (level >= 16) {
            return 5 * level - 38;
        }
        return 2 * level + 7;
    }
}
