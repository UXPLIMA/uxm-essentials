package com.uxplima.uxmessentials.shared.application.port;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PresenceTraits;

public interface NetworkPresence {

    Duration SWITCH_WINDOW = Duration.ofSeconds(3);

    String localServer();

    Optional<OnlinePlayer> find(UUID player);

    Optional<OnlinePlayer> findByName(String name);

    default NameMatch matchByName(String name) {
        return NameMatch.of(findByName(name).map(OnlinePlayer::player));
    }

    List<OnlinePlayer> onServer(String server);

    List<OnlinePlayer> online();

    default Optional<PresenceTraits> traits(UUID player) {
        return Optional.empty();
    }

    default Optional<String> cameFrom(UUID player, Duration within) {
        return find(player).map(OnlinePlayer::server).filter(server -> !server.equals(localServer()));
    }

    default boolean isOnline(UUID player) {
        return find(player).isPresent();
    }

    default boolean isLive(String server) {
        return server.equals(localServer()) || !onServer(server).isEmpty();
    }
}
