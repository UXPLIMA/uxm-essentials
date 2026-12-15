package com.uxplima.uxmessentials.playerstate.adapter.outbound;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.playerstate.application.port.ClearInventoryPreferences;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.item.PdcFlag;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PdcClearInventoryPreferences implements ClearInventoryPreferences {

    private static final NamespacedKey CONFIRM_KEY =
            Objects.requireNonNull(NamespacedKey.fromString("uxmessentials:ci-confirm"), "ci-confirm key");

    @Override
    public boolean confirmEnabled(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return false;
        }
        return PdcFlag.get(player.getPersistentDataContainer(), CONFIRM_KEY);
    }

    @Override
    public boolean toggleConfirm(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return false;
        }
        boolean nowOn = !confirmEnabled(who);
        PdcFlag.set(player.getPersistentDataContainer(), CONFIRM_KEY, nowOn);
        return nowOn;
    }
}
