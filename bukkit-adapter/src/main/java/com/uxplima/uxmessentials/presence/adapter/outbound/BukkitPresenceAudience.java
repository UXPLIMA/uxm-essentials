package com.uxplima.uxmessentials.presence.adapter.outbound;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.presence.application.port.PresenceAudience;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitPresenceAudience implements PresenceAudience {

    @Override
    public List<PlayerRef> online() {
        List<PlayerRef> audience = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            audience.add(BukkitRefs.toRef(player));
        }
        return List.copyOf(audience);
    }
}
