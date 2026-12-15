package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class OwningThreadReads {

    static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(2);

    static final Duration STALL_LOG_INTERVAL = Duration.ofMinutes(1);

    public interface Threads {

        boolean onTickThread();

        boolean onGlobalThread();

        boolean ownsPlayer(PlayerRef player);

        boolean ownsPosition(Position at);

        boolean stopping();
    }

    private final Scheduler scheduler;
    private final Threads threads;
    private final Duration timeout;
    private final Logger log;
    private final LongSupplier nanoTime;
    private final AtomicInteger unreportedStalls = new AtomicInteger();
    private final AtomicLong lastStallReport = new AtomicLong(Long.MIN_VALUE);

    public OwningThreadReads(
            Scheduler scheduler, Threads threads, Duration timeout, Logger log, LongSupplier nanoTime) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.threads = Objects.requireNonNull(threads, "threads");
        this.timeout = Objects.requireNonNull(timeout, "timeout");
        this.log = Objects.requireNonNull(log, "log");
        this.nanoTime = Objects.requireNonNull(nanoTime, "nanoTime");
    }

    public static OwningThreadReads onServer(Scheduler scheduler, Plugin plugin, Logger log) {
        Objects.requireNonNull(plugin, "plugin");
        return new OwningThreadReads(
                scheduler, new ServerThreads(scheduler, plugin), DEFAULT_TIMEOUT, log, System::nanoTime);
    }

    public <T> T forPlayer(PlayerRef player, Supplier<T> read, T gone, T unanswered) {
        Objects.requireNonNull(player, "player");
        if (player.isSystem()) {
            return Objects.requireNonNull(gone, "gone");
        }
        return answer(
                read,
                gone,
                unanswered,
                () -> threads.ownsPlayer(player),
                (task, retired) -> scheduler.onEntity(player, task, retired));
    }

    public <T> T at(Position at, Supplier<T> read, T gone, T unanswered) {
        Objects.requireNonNull(at, "at");
        return answer(
                read,
                gone,
                unanswered,
                () -> threads.ownsPosition(at),
                (task, retired) -> scheduler.onRegion(at, task, retired));
    }

    private <T> T answer(Supplier<T> read, T gone, T unanswered, Owner owner, Hop hop) {
        Objects.requireNonNull(read, "read");
        Objects.requireNonNull(gone, "gone");
        Objects.requireNonNull(unanswered, "unanswered");
        if (threads.stopping()) {
            return unanswered;
        }
        if (threads.onTickThread()) {
            if (owner.ownsIt()) {
                return read.get();
            }
            if (!threads.onGlobalThread()) {
                return unanswered;
            }
        }
        CompletableFuture<T> answer = new CompletableFuture<>();
        try {
            hop.schedule(() -> settle(answer, read), () -> answer.complete(gone));
        } catch (RuntimeException refused) {
            return unanswered;
        }
        return await(answer, unanswered);
    }

    private static <T> void settle(CompletableFuture<T> answer, Supplier<T> read) {
        try {
            answer.complete(read.get());
        } catch (RuntimeException failure) {
            answer.completeExceptionally(failure);
        }
    }

    private <T> T await(CompletableFuture<T> answer, T unanswered) {
        try {
            return answer.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException stalled) {
            answer.complete(unanswered);
            reportStall();
            return unanswered;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return unanswered;
        } catch (ExecutionException failed) {
            if (failed.getCause() instanceof RuntimeException failure) {
                throw failure;
            }
            throw new IllegalStateException("owning thread read failed", failed.getCause());
        }
    }

    private void reportStall() {
        unreportedStalls.incrementAndGet();
        long now = nanoTime.getAsLong();
        long last = lastStallReport.get();
        if (last != Long.MIN_VALUE && now - last < STALL_LOG_INTERVAL.toNanos()) {
            return;
        }
        if (lastStallReport.compareAndSet(last, now)) {
            int stalls = unreportedStalls.getAndSet(0);
            log.warn(
                    "event=owning_thread_read_timeout timeout_ms={} stalls={}",
                    String.valueOf(timeout.toMillis()),
                    String.valueOf(stalls));
        }
    }

    @FunctionalInterface
    private interface Owner {
        boolean ownsIt();
    }

    @FunctionalInterface
    private interface Hop {
        void schedule(Runnable task, Runnable retired);
    }

    private record ServerThreads(Scheduler scheduler, Plugin plugin) implements Threads {

        @Override
        public boolean onTickThread() {
            return Bukkit.isPrimaryThread();
        }

        @Override
        public boolean onGlobalThread() {
            return scheduler.onGlobalThread();
        }

        @Override
        public boolean ownsPlayer(PlayerRef player) {
            return scheduler.ownsEntity(player);
        }

        @Override
        public boolean ownsPosition(Position at) {
            World world = Bukkit.getWorld(at.world().uid());
            return world != null && Bukkit.isOwnedByCurrentRegion(world, at.blockX() >> 4, at.blockZ() >> 4);
        }

        @Override
        public boolean stopping() {
            return !plugin.isEnabled();
        }
    }
}
