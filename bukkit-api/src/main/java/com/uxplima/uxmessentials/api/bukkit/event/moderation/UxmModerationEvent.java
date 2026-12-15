package com.uxplima.uxmessentials.api.bukkit.event.moderation;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class UxmModerationEvent extends UxmPlayerEvent {

    private final Instant at;

    protected UxmModerationEvent(UUID targetId, String targetName, Instant at) {
        super(targetId, targetName);
        this.at = Objects.requireNonNull(at, "at");
    }

    public Instant getAt() {
        return at;
    }
}
