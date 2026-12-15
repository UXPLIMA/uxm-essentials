package com.uxplima.uxmessentials.playerstate.adapter.outbound;

import java.time.Duration;
import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VanillaPlaytime {

    private static final long MILLIS_PER_TICK = 50L;

    private final Scheduler scheduler;

    public VanillaPlaytime(Scheduler scheduler) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public void read(PlayerRef who, Consumer<Duration> then) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(then, "then");
        Runnable offline = () -> scheduler.async(() -> then.accept(of(Bukkit.getOfflinePlayer(who.uuid()))));
        scheduler.onEntity(
                who,
                () -> {
                    Player player = Bukkit.getPlayer(who.uuid());
                    Duration played = player == null ? Duration.ZERO : of(player);
                    scheduler.async(() -> then.accept(played));
                },
                offline);
    }

    public static Duration of(OfflinePlayer account) {
        Objects.requireNonNull(account, "account");
        try {
            return Duration.ofMillis(account.getStatistic(Statistic.PLAY_ONE_MINUTE) * MILLIS_PER_TICK);
        } catch (IllegalArgumentException | UnsupportedOperationException unavailable) {
            return Duration.ZERO;
        }
    }
}
