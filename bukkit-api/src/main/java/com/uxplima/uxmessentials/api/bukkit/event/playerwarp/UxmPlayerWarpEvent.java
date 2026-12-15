package com.uxplima.uxmessentials.api.bukkit.event.playerwarp;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class UxmPlayerWarpEvent extends UxmPlayerEvent {

    private final String warpName;

    protected UxmPlayerWarpEvent(UUID ownerId, String ownerName, String warpName) {
        super(ownerId, ownerName);
        this.warpName = Objects.requireNonNull(warpName, "warpName");
    }

    public String getWarpName() {
        return warpName;
    }
}
