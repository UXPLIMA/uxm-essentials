package com.uxplima.uxmessentials.vanish.adapter.outbound;

import java.util.Objects;

import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.port.VanishPickupPreferences;
import com.uxplima.uxmlib.item.PdcFlag;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PdcVanishPickup implements VanishPickupPreferences {

    private static final NamespacedKey PICKUP_KEY =
            Objects.requireNonNull(NamespacedKey.fromString("uxmessentials:vanish_pickup"), "vanish_pickup key");

    private final Server server;
    private final boolean defaultPicksUp;

    public PdcVanishPickup(Server server, boolean defaultPicksUp) {
        this.server = Objects.requireNonNull(server, "server");
        this.defaultPicksUp = defaultPicksUp;
    }

    @Override
    public boolean picksUp(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = server.getPlayer(who.uuid());
        if (player == null) {
            return defaultPicksUp;
        }
        return PdcFlag.getOrDefault(player.getPersistentDataContainer(), PICKUP_KEY, defaultPicksUp);
    }

    @Override
    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = server.getPlayer(who.uuid());
        if (player == null) {
            return defaultPicksUp;
        }
        boolean nowPicksUp = !picksUp(who);
        PdcFlag.set(player.getPersistentDataContainer(), PICKUP_KEY, nowPicksUp);
        return nowPicksUp;
    }
}
