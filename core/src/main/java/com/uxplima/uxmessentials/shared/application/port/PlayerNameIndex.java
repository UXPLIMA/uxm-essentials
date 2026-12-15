package com.uxplima.uxmessentials.shared.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PlayerNameIndex {

    List<PlayerRef> byName(String name);

    default List<PlayerRef> storedUnder(String name) {
        return byName(name);
    }

    default Optional<PlayerRef> byUuid(UUID uuid) {
        return Optional.empty();
    }

    default Optional<PlayerRef> storedByUuid(UUID uuid) {
        return byUuid(uuid);
    }

    default boolean shared(String name) {
        return true;
    }

    default void joining(UUID uuid, String name) {}

    void record(UUID uuid, String name);

    void learn(UUID uuid, String name);
}
