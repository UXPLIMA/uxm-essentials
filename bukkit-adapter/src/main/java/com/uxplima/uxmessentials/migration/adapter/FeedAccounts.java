package com.uxplima.uxmessentials.migration.adapter;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;

import com.uxplima.uxmessentials.shared.domain.PlayerName;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class FeedAccounts {

    private final Server server;
    private final Supplier<List<PlayerName>> stored;

    FeedAccounts(Server server, Supplier<List<PlayerName>> stored) {
        this.server = Objects.requireNonNull(server, "server");
        this.stored = Objects.requireNonNull(stored, "stored");
    }

    Stream<Account> all() {
        Map<UUID, String> names = new HashMap<>();
        for (PlayerName row : stored.get()) {
            names.putIfAbsent(row.uuid(), row.name());
        }
        Set<UUID> seen = new HashSet<>();
        Stream<Account> here = Stream.of(server.getOfflinePlayers())
                .filter(player -> seen.add(player.getUniqueId()))
                .map(player -> new Account(player, nameOf(player, names)));
        Stream<Account> elsewhere = names.entrySet().stream()
                .filter(entry -> !seen.contains(entry.getKey()))
                .map(entry -> new Account(server.getOfflinePlayer(entry.getKey()), entry.getValue()));
        return Stream.concat(here, elsewhere);
    }

    private static String nameOf(OfflinePlayer player, Map<UUID, String> names) {
        String own = player.getName();
        if (own != null) {
            return own;
        }
        String known = names.get(player.getUniqueId());
        return known != null ? known : player.getUniqueId().toString();
    }

    record Account(OfflinePlayer player, String name) {}
}
