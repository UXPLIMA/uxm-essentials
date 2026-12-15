package com.uxplima.uxmessentials.shared.application.port;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerName;

public interface PlayerNameRepository {

    List<PlayerName> loadRecent(int limit);

    List<PlayerName> underName(String name, int limit);

    Set<String> sharedNames();

    Optional<PlayerName> byUuid(UUID uuid);

    void upsert(PlayerName record);

    int count();
}
