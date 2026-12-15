package com.uxplima.uxmessentials.shared.adapter.outbound.lookup;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface OfflineProfiles {

    Optional<PlayerRef> byName(String name);

    Optional<PlayerRef> byUuid(UUID uuid);
}
