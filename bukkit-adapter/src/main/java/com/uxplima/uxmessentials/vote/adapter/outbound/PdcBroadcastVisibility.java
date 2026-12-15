package com.uxplima.uxmessentials.vote.adapter.outbound;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.BroadcastVisibility;
import com.uxplima.uxmlib.item.PdcFlag;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PdcBroadcastVisibility implements BroadcastVisibility {

    private final NamespacedKey broadcastOffKey;

    public PdcBroadcastVisibility(Plugin plugin) {
        this.broadcastOffKey = new NamespacedKey(Objects.requireNonNull(plugin, "plugin"), "vote-broadcast-off");
    }

    @Override
    public boolean receivesBroadcasts(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return true;
        }
        return currentlyReceives(player);
    }

    @Override
    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return true;
        }
        boolean nowReceives = !currentlyReceives(player);
        PdcFlag.set(player.getPersistentDataContainer(), broadcastOffKey, !nowReceives);
        return nowReceives;
    }

    private boolean currentlyReceives(Player player) {
        return !PdcFlag.get(player.getPersistentDataContainer(), broadcastOffKey);
    }
}
