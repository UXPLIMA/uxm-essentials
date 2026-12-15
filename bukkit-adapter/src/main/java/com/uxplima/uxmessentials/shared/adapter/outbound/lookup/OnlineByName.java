package com.uxplima.uxmessentials.shared.adapter.outbound.lookup;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class OnlineByName {

    private OnlineByName() {}

    public static @Nullable Player player(PlayerLookup lookup, String name) {
        return player(Objects.requireNonNull(lookup, "lookup").matchOnlineByName(name));
    }

    public static @Nullable Player player(NameMatch match) {
        Optional<PlayerRef> found = Objects.requireNonNull(match, "match").player();
        return found.isPresent() ? Bukkit.getPlayer(found.get().uuid()) : null;
    }
}
