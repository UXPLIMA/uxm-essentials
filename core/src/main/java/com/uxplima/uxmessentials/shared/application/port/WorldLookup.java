package com.uxplima.uxmessentials.shared.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.WorldRef;

public interface WorldLookup {

    Optional<WorldRef> findByName(String name);

    Optional<WorldRef> findByUid(UUID uid);

    default Optional<WorldRef> findByKey(String key) {
        return Optional.empty();
    }
}
