package com.uxplima.uxmessentials.api.bukkit.event.moderation;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class UxmJailLocationEvent extends UxmPlayerEvent {

    private final String jail;
    private final Instant at;

    protected UxmJailLocationEvent(UUID actorId, String actorName, String jail, Instant at) {
        super(actorId, actorName);
        this.jail = Objects.requireNonNull(jail, "jail");
        this.at = Objects.requireNonNull(at, "at");
    }

    public String getJail() {
        return jail;
    }

    public Instant getAt() {
        return at;
    }
}
