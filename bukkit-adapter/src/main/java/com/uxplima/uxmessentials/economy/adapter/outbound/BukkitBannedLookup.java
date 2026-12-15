package com.uxplima.uxmessentials.economy.adapter.outbound;

import org.bukkit.Bukkit;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitBannedLookup implements BaltopSnapshots.BannedLookup {

    @Override
    public boolean isBanned(PlayerRef owner) {
        return Bukkit.getOfflinePlayer(owner.uuid()).isBanned();
    }
}
