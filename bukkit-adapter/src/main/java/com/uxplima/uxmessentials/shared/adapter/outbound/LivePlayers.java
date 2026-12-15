package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LivePlayers {

    private LivePlayers() {}

    public static Optional<Player> of(PlayerRef ref) {
        Objects.requireNonNull(ref, "ref");
        Player player = Bukkit.getPlayer(ref.uuid());
        return player != null && player.isOnline() ? Optional.of(player) : Optional.empty();
    }
}
