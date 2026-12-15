package com.uxplima.uxmessentials.vote.adapter.outbound;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.ReminderPreferences;
import com.uxplima.uxmlib.item.PdcFlag;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PdcReminderPreferences implements ReminderPreferences {

    private final NamespacedKey remindOffKey;

    public PdcReminderPreferences(Plugin plugin) {
        this.remindOffKey = new NamespacedKey(Objects.requireNonNull(plugin, "plugin"), "vote-remind-off");
    }

    @Override
    public boolean wantsReminders(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return true;
        }
        return currentlyWants(player);
    }

    @Override
    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return true;
        }
        boolean nowWants = !currentlyWants(player);
        PdcFlag.set(player.getPersistentDataContainer(), remindOffKey, !nowWants);
        return nowWants;
    }

    private boolean currentlyWants(Player player) {
        return !PdcFlag.get(player.getPersistentDataContainer(), remindOffKey);
    }
}
