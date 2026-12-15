package com.uxplima.uxmessentials.api.bukkit.event.hologram;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class UxmHologramEvent extends UxmPlayerEvent {

    private final String hologramName;

    protected UxmHologramEvent(UUID actorId, String actorName, String hologramName) {
        super(actorId, actorName);
        this.hologramName = Objects.requireNonNull(hologramName, "hologramName");
    }

    public String getHologramName() {
        return hologramName;
    }
}
