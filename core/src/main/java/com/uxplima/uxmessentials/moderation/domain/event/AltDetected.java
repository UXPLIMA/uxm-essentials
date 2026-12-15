package com.uxplima.uxmessentials.moderation.domain.event;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record AltDetected(UUID uuid, String ip, List<UUID> matched, boolean kicked) implements ModerationEvent {

    public AltDetected {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(ip, "ip");
        matched = List.copyOf(Objects.requireNonNull(matched, "matched"));
    }
}
