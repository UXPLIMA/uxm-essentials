package com.uxplima.uxmessentials.shared.adapter.outbound.lookup;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerNames {

    private PlayerNames() {}

    public static Function<UUID, String> resolver(PlayerLookup lookup) {
        Objects.requireNonNull(lookup, "lookup");
        return uuid -> lookup.findByUuid(uuid).map(PlayerRef::name).orElse(uuid.toString());
    }
}
