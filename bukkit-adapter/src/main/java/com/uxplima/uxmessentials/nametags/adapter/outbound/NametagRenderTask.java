package com.uxplima.uxmessentials.nametags.adapter.outbound;

import java.time.Duration;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.AnimationRegistry;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NametagRenderTask {

    private final Scheduler scheduler;
    private final PacketNametagPresenter presenter;
    private final AnimationRegistry animations;
    private final Logger log;
    private final Supplier<Duration> interval;
    private final BooleanSupplier running;

    public NametagRenderTask(
            Scheduler scheduler,
            PacketNametagPresenter presenter,
            AnimationRegistry animations,
            Logger log,
            Supplier<Duration> interval,
            BooleanSupplier running) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.presenter = Objects.requireNonNull(presenter, "presenter");
        this.animations = Objects.requireNonNull(animations, "animations");
        this.log = Objects.requireNonNull(log, "log");
        this.interval = Objects.requireNonNull(interval, "interval");
        this.running = Objects.requireNonNull(running, "running");
    }

    public void start() {
        scheduleNext();
    }

    public void refreshNow() {
        if (!running.getAsBoolean()) {
            return;
        }
        scheduler.onGlobal(() -> {
            if (!running.getAsBoolean()) {
                return;
            }
            for (Player player : Bukkit.getOnlinePlayers()) {
                com.uxplima.uxmessentials.shared.domain.PlayerRef ref = BukkitRefs.toRef(player);
                scheduler.onEntity(ref, () -> {
                    Player live = Bukkit.getPlayer(ref.uuid());
                    if (live != null && live.isOnline() && running.getAsBoolean()) {
                        presenter.refresh(live);
                    }
                });
            }
        });
    }

    private void scheduleNext() {
        if (!running.getAsBoolean()) {
            return;
        }
        scheduler.asyncAfter(Objects.requireNonNull(interval.get(), "interval"), this::tick);
    }

    private void tick() {
        if (!running.getAsBoolean()) {
            return;
        }
        try {
            animations.advance();
            scheduler.onGlobal(() -> {
                if (!running.getAsBoolean()) {
                    return;
                }
                for (Player player : Bukkit.getOnlinePlayers()) {
                    scheduler.onEntity(BukkitRefs.toRef(player), () -> presenter.update(player));
                }
            });
        } catch (RuntimeException failure) {
            log.error("nametag reconcile tick failed", failure);
        }
        scheduleNext();
    }
}
