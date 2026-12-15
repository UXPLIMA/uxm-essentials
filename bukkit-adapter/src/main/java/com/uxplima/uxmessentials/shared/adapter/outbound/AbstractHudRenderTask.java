package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.hud.AnimationRegistry;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class AbstractHudRenderTask {

    private final Scheduler scheduler;
    private final AnimationRegistry animations;
    private final Logger log;
    private final Supplier<Duration> interval;
    private final BooleanSupplier running;
    private final Set<UUID> pendingPlayers = ConcurrentHashMap.newKeySet();

    private int slice;

    static final Duration SLICE = Duration.ofMillis(50);

    protected AbstractHudRenderTask(
            Scheduler scheduler,
            AnimationRegistry animations,
            Logger log,
            Supplier<Duration> interval,
            BooleanSupplier running) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.animations = Objects.requireNonNull(animations, "animations");
        this.log = Objects.requireNonNull(log, "log");
        this.interval = Objects.requireNonNull(interval, "interval");
        this.running = Objects.requireNonNull(running, "running");
    }

    public final void start() {
        scheduleNext();
    }

    public final void refreshNow() {
        if (!running.getAsBoolean()) {
            return;
        }
        scheduler.onGlobal(() -> {
            if (!running.getAsBoolean()) {
                return;
            }
            for (Player player : Bukkit.getOnlinePlayers()) {
                enqueue(player);
            }
        });
    }

    private void scheduleNext() {
        if (!running.getAsBoolean()) {
            return;
        }
        Duration every = Objects.requireNonNull(interval.get(), "interval");
        scheduler.asyncAfter(every.dividedBy(slicesIn(every)), this::tick);
    }

    private void tick() {
        if (!running.getAsBoolean()) {
            return;
        }
        try {
            int slices = slicesIn(Objects.requireNonNull(interval.get(), "interval"));
            int current = slice % slices;
            slice = (current + 1) % slices;
            if (current == 0) {
                animations.advance();
            }
            scheduler.onGlobal(() -> {
                if (!running.getAsBoolean()) {
                    return;
                }
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (Math.floorMod(player.getUniqueId().hashCode(), slices) == current) {
                        enqueue(player);
                    }
                }
            });
        } catch (RuntimeException failure) {
            log.error(tickFailureMessage(), failure);
        }
        scheduleNext();
    }

    private static int slicesIn(Duration every) {
        return (int) Math.max(1, Math.min(Integer.MAX_VALUE, every.toMillis() / SLICE.toMillis()));
    }

    private void enqueue(Player player) {
        PlayerRef ref = BukkitRefs.toRef(player);
        if (pendingPlayers.add(ref.uuid())) {
            scheduler.onEntity(ref, () -> renderPending(ref), () -> pendingPlayers.remove(ref.uuid()));
        }
    }

    private void renderPending(PlayerRef ref) {
        try {
            Player live = Bukkit.getPlayer(ref.uuid());
            if (live != null && live.isOnline() && running.getAsBoolean()) {
                renderFor(live);
            }
        } catch (RuntimeException failure) {
            log.error(tickFailureMessage(), failure);
        } finally {
            pendingPlayers.remove(ref.uuid());
        }
    }

    protected abstract void renderFor(Player player);

    protected abstract String tickFailureMessage();
}
