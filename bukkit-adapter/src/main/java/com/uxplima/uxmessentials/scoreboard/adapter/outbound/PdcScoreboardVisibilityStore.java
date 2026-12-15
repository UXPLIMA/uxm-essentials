package com.uxplima.uxmessentials.scoreboard.adapter.outbound;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.scoreboard.application.port.ScoreboardVisibilityStore;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.item.PdcFlag;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PdcScoreboardVisibilityStore implements ScoreboardVisibilityStore {

    private final NamespacedKey hiddenKey;

    public PdcScoreboardVisibilityStore(Plugin plugin) {
        this.hiddenKey = new NamespacedKey(Objects.requireNonNull(plugin, "plugin"), "scoreboard-hidden");
    }

    @Override
    public boolean hidden(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return true;
        }
        return isHidden(player);
    }

    @Override
    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return false;
        }
        boolean nowHidden = !isHidden(player);
        PdcFlag.set(player.getPersistentDataContainer(), hiddenKey, nowHidden);
        return nowHidden;
    }

    @Override
    public void forget(PlayerRef who) {
        Objects.requireNonNull(who, "who");
    }

    private boolean isHidden(Player player) {
        return PdcFlag.get(player.getPersistentDataContainer(), hiddenKey);
    }
}
