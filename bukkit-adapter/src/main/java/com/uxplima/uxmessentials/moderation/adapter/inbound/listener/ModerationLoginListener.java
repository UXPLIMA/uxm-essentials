package com.uxplima.uxmessentials.moderation.adapter.inbound.listener;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerLoginEvent;

import com.uxplima.uxmessentials.moderation.application.LoginEnforcement;
import com.uxplima.uxmessentials.moderation.application.LoginGate;
import com.uxplima.uxmessentials.moderation.application.ModerationGuard;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@SuppressWarnings("deprecation")
@NullMarked
public final class ModerationLoginListener implements Listener {

    private static final String LOCKDOWN_BYPASS = EnforcementPermissions.MODERATION_LOCKDOWN_BYPASS;

    private final LoginGate gate;

    public ModerationLoginListener(LoginGate gate) {
        this.gate = Objects.requireNonNull(gate, "gate");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            gate.forget(event.getUniqueId());
            return;
        }
        PlayerRef who = new PlayerRef(event.getUniqueId(), event.getName());
        Optional<String> refusal = gate.preLogin(who, event.getAddress().getHostAddress());
        refusal.ifPresent(
                reason -> event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, StyledText.render(reason)));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLoginDecided(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            gate.forget(event.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLogin(PlayerLoginEvent event) {
        Player player = event.getPlayer();
        if (event.getResult() != PlayerLoginEvent.Result.ALLOWED) {
            gate.forget(player.getUniqueId());
            return;
        }
        PlayerRef who = new PlayerRef(player.getUniqueId(), player.getName());
        LoginEnforcement.Decision decision = gate.login(
                who,
                event.getAddress().getHostAddress(),
                player.hasPermission(LOCKDOWN_BYPASS),
                player.hasPermission(ModerationGuard.EXEMPT_NODE));
        if (!decision.allowed()) {
            event.disallow(
                    decision.retry() ? PlayerLoginEvent.Result.KICK_OTHER : PlayerLoginEvent.Result.KICK_BANNED,
                    StyledText.render(decision.kickReason().orElse("")));
        }
    }
}
