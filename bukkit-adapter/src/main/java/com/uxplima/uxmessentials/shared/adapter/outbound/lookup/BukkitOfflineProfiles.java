package com.uxplima.uxmessentials.shared.adapter.outbound.lookup;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitOfflineProfiles implements OfflineProfiles {

    @Override
    public Optional<PlayerRef> byName(String name) {
        Objects.requireNonNull(name, "name");
        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
        if (cached == null) {
            return Optional.empty();
        }
        String resolved = cached.getName();
        if (!cached.hasPlayedBefore() || resolved == null) {
            return Optional.empty();
        }
        return Optional.of(new PlayerRef(cached.getUniqueId(), resolved));
    }

    @Override
    public Optional<PlayerRef> byUuid(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        String name = Bukkit.getOfflinePlayer(uuid).getName();
        return name == null ? Optional.empty() : Optional.of(new PlayerRef(uuid, name));
    }
}
