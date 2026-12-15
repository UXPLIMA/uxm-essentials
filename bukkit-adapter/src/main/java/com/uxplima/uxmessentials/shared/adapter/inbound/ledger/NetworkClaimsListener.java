package com.uxplima.uxmessentials.shared.adapter.inbound.ledger;

import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.ledger.PdcLocalClaims;
import com.uxplima.uxmessentials.shared.application.ledger.LocalClaims;
import com.uxplima.uxmessentials.shared.application.ledger.NetworkClaims;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NetworkClaimsListener implements Listener {

    static final Duration LOGIN_WAIT = Duration.ofSeconds(3);

    private final NetworkClaims claims;
    private final PdcLocalClaims local;
    private final Scheduler scheduler;
    private final Logger log;
    private final Map<Player, Long> sessions = Collections.synchronizedMap(new IdentityHashMap<>());

    public NetworkClaimsListener(NetworkClaims claims, PdcLocalClaims local, Scheduler scheduler, Logger log) {
        this.claims = Objects.requireNonNull(claims, "claims");
        this.local = Objects.requireNonNull(local, "local");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        UUID player = event.getUniqueId();
        try {
            claims.load(player).get(LOGIN_WAIT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (TimeoutException slow) {
            log.warn(
                    "event=network_claims_slow player={} waited_ms={}; kits and cooldowns stay locked until read",
                    event.getName(),
                    String.valueOf(LOGIN_WAIT.toMillis()));
        } catch (ExecutionException | CancellationException ended) {
            log.debug("event=network_claims_read_abandoned player={}", event.getName());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        join(player);
        carryOver(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Long session = sessions.remove(player);
        if (session != null) {
            claims.drop(player.getUniqueId(), session);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onConnectionClose(PlayerConnectionCloseEvent event) {
        claims.dropUnjoined(event.getPlayerUniqueId());
    }

    public void adoptOnline(Collection<? extends Player> online) {
        for (Player player : online) {
            join(player);
            scheduler.onEntity(BukkitRefs.toRef(player), () -> carryOver(player));
        }
    }

    private void join(Player player) {
        sessions.put(player, claims.joined(player.getUniqueId()));
    }

    private void carryOver(Player player) {
        if (local.carried(player)) {
            return;
        }
        LocalClaims stamps = local.read(player);
        if (stamps.isEmpty()) {
            local.markCarried(player);
            return;
        }
        PlayerRef ref = BukkitRefs.toRef(player);
        claims.carryOver(player.getUniqueId(), stamps, () -> scheduler.onEntity(ref, () -> local.markCarried(player)));
    }
}
