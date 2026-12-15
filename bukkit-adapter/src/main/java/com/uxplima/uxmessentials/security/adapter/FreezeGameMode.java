package com.uxplima.uxmessentials.security.adapter;

import java.util.Locale;
import java.util.Objects;

import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.security.domain.SpectatorPolicy;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class FreezeGameMode {

    private final NamespacedKey key;
    private final SpectatorPolicy policy;

    public FreezeGameMode(Plugin plugin, SpectatorPolicy policy) {
        Objects.requireNonNull(plugin, "plugin");
        this.key = new NamespacedKey(plugin, "verify_gamemode");
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    public void apply(Player player) {
        Objects.requireNonNull(player, "player");
        if (policy == SpectatorPolicy.NONE || player.getGameMode() != GameMode.SPECTATOR) {
            return;
        }
        if (!player.getPersistentDataContainer().has(key, PersistentDataType.STRING)) {
            player.getPersistentDataContainer().set(key, PersistentDataType.STRING, GameMode.SPECTATOR.name());
        }
        player.setGameMode(target());
    }

    public void restore(Player player) {
        Objects.requireNonNull(player, "player");
        String stamped = player.getPersistentDataContainer().get(key, PersistentDataType.STRING);
        if (stamped == null) {
            return;
        }
        player.getPersistentDataContainer().remove(key);
        GameMode previous = parse(stamped);
        if (previous != null && player.getGameMode() != previous) {
            player.setGameMode(previous);
        }
    }

    private GameMode target() {
        return policy == SpectatorPolicy.SURVIVAL ? GameMode.SURVIVAL : GameMode.ADVENTURE;
    }

    private static @Nullable GameMode parse(String stamped) {
        for (GameMode mode : GameMode.values()) {
            if (mode.name().equals(stamped.toUpperCase(Locale.ROOT))) {
                return mode;
            }
        }
        return null;
    }
}
