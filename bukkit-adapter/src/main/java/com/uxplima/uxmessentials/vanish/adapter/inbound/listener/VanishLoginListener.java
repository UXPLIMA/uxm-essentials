package com.uxplima.uxmessentials.vanish.adapter.inbound.listener;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.vanish.application.RememberVanish;
import com.uxplima.uxmessentials.vanish.domain.StoredVanish;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VanishLoginListener implements Listener {

    private static final Duration HELD_FOR = Duration.ofMinutes(1);

    public record Read(Optional<StoredVanish> stored, Instant readAt) {

        public Read {
            Objects.requireNonNull(stored, "stored");
            Objects.requireNonNull(readAt, "readAt");
        }
    }

    private record Held(Read read, long at) {}

    private final RememberVanish remember;
    private final Scheduler scheduler;
    private final Logger log;
    private final Duration timeout;
    private final ConcurrentHashMap<UUID, Held> held = new ConcurrentHashMap<>();

    public VanishLoginListener(RememberVanish remember, Scheduler scheduler, Logger log, Duration timeout) {
        this.remember = Objects.requireNonNull(remember, "remember");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.timeout = Objects.requireNonNull(timeout, "timeout");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        UUID player = event.getUniqueId();
        held.remove(player);
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        CompletableFuture<Optional<StoredVanish>> answer = new CompletableFuture<>();
        Instant readAt = Instant.now();
        scheduler.async(() -> {
            try {
                answer.complete(remember.load(player));
            } catch (RuntimeException failed) {
                answer.completeExceptionally(failed);
            }
        });
        try {
            hold(player, answer.get(timeout.toMillis(), TimeUnit.MILLISECONDS), readAt);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (Exception failure) {
            log.warn("event=vanish_login_read_failed player={} reason={}", event.getName(), failure.toString());
        }
    }

    public @Nullable Read take(UUID player) {
        Objects.requireNonNull(player, "player");
        Held answer = held.remove(player);
        return answer == null ? null : answer.read();
    }

    public void clear() {
        held.clear();
    }

    private void hold(UUID player, Optional<StoredVanish> stored, Instant readAt) {
        long now = System.currentTimeMillis();
        held.values().removeIf(answer -> now - answer.at() > HELD_FOR.toMillis());
        held.put(player, new Held(new Read(stored, readAt), now));
    }
}
