package com.uxplima.uxmessentials.api.bukkit.event.vault;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class UxmVaultEvent extends UxmPlayerEvent {

    private final int index;
    private final Instant at;

    protected UxmVaultEvent(UUID ownerId, String ownerName, int index, Instant at) {
        super(ownerId, ownerName);
        this.index = index;
        this.at = Objects.requireNonNull(at, "at");
    }

    public int getIndex() {
        return index;
    }

    public Instant getAt() {
        return at;
    }
}
