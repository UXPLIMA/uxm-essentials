package com.uxplima.uxmessentials.poses.adapter.outbound;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.poses.application.port.PlayerSitPreferences;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.item.PdcFlag;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PdcPlayerSitPreferences implements PlayerSitPreferences {

    private static final NamespacedKey ALLOW_KEY = Objects.requireNonNull(
            NamespacedKey.fromString("uxmessentials:poses_playersit_allow"), "poses_playersit_allow key");

    @Override
    public boolean allowsSitting(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return true;
        }
        return PdcFlag.getOrDefault(player.getPersistentDataContainer(), ALLOW_KEY, true);
    }

    @Override
    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return true;
        }
        boolean nowAllows = !allowsSitting(who);
        PdcFlag.set(player.getPersistentDataContainer(), ALLOW_KEY, nowAllows);
        return nowAllows;
    }
}
