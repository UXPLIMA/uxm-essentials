package com.uxplima.uxmessentials.skin.adapter.inbound.listener;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.skin.adapter.outbound.PaperSkinView;
import com.uxplima.uxmessentials.skin.application.DressLogin;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SkinLoginListener implements Listener {

    private final DressLogin dressLogin;
    private final Scheduler scheduler;
    private final Logger log;
    private final Duration timeout;
    private final BooleanSupplier active;
    private final Consumer<UUID> forgetCached;

    public SkinLoginListener(
            DressLogin dressLogin,
            Scheduler scheduler,
            Logger log,
            Duration timeout,
            BooleanSupplier active,
            Consumer<UUID> forgetCached) {
        this.dressLogin = Objects.requireNonNull(dressLogin, "dressLogin");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.timeout = Objects.requireNonNull(timeout, "timeout");
        this.active = Objects.requireNonNull(active, "active");
        this.forgetCached = Objects.requireNonNull(forgetCached, "forgetCached");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (!active.getAsBoolean() || event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        Optional<DressLogin.Dressed> dressed = resolve(event.getUniqueId(), event.getName());
        if (dressed.isEmpty()) {
            return;
        }
        PlayerProfile profile = event.getPlayerProfile();
        PaperSkinView.of(profile).dress(dressed.get().texture());
        event.setPlayerProfile(profile);
    }

    private Optional<DressLogin.Dressed> resolve(UUID player, String username) {
        CompletableFuture<Optional<DressLogin.Dressed>> answer = new CompletableFuture<>();
        scheduler.async(() -> {
            forgetCached.accept(player);
            answer.complete(dressLogin.resolve(player, username));
        });
        try {
            return answer.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception failure) {
            log.warn("event=skin_login_lookup_failed player={} reason={}", username, failure.toString());
            return Optional.empty();
        }
    }
}
