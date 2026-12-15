package com.uxplima.uxmessentials.vaults.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.application.ReturnVaultItems;

public final class VaultReturnListener implements Listener {

    private final ReturnVaultItems returns;
    private final Scheduler scheduler;

    public VaultReturnListener(ReturnVaultItems returns, Scheduler scheduler) {
        this.returns = Objects.requireNonNull(returns, "returns");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        PlayerRef player = BukkitRefs.toRef(event.getPlayer());
        scheduler.async(() -> returns.deliverKept(player));
    }
}
