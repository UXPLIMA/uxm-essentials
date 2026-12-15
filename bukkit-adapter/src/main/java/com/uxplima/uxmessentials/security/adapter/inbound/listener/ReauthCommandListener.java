package com.uxplima.uxmessentials.security.adapter.inbound.listener;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.uxmessentials.security.adapter.ReauthController;
import com.uxplima.uxmessentials.security.adapter.ReauthState;
import com.uxplima.uxmessentials.security.domain.ReauthPolicy;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ReauthCommandListener implements Listener {

    private static final String BYPASS_PERMISSION = EnforcementPermissions.SECURITY_BYPASS;

    private final boolean enabled;
    private final ReauthPolicy policy;
    private final ReauthState reauthState;
    private final ReauthController controller;
    private final Clock clock;

    public ReauthCommandListener(
            boolean enabled, ReauthPolicy policy, ReauthState reauthState, ReauthController controller, Clock clock) {
        this.enabled = enabled;
        this.policy = Objects.requireNonNull(policy, "policy");
        this.reauthState = Objects.requireNonNull(reauthState, "reauthState");
        this.controller = Objects.requireNonNull(controller, "controller");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!enabled || policy.isEmpty()) {
            return;
        }
        String message = event.getMessage();
        if (!policy.isProtected(message)) {
            return;
        }
        Player player = event.getPlayer();
        if (player.hasPermission(BYPASS_PERMISSION)) {
            return;
        }
        Instant now = clock.instant();
        if (policy.decide(message, reauthState.lastVerified(player.getUniqueId()), now)
                == ReauthPolicy.Decision.ALLOW) {
            return;
        }
        event.setCancelled(true);
        controller.require(player, message);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        controller.onQuit(BukkitRefs.toRef(event.getPlayer()));
    }
}
