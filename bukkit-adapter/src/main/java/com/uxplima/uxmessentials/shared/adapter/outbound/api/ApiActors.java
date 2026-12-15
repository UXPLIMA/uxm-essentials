package com.uxplima.uxmessentials.shared.adapter.outbound.api;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ApiActors {

    private ApiActors() {}

    public static PlayerRef of(String source) {
        Objects.requireNonNull(source, "source");
        UUID id = UUID.nameUUIDFromBytes(("uxmessentials:api:" + source).getBytes(StandardCharsets.UTF_8));
        return new PlayerRef(id, source);
    }
}
