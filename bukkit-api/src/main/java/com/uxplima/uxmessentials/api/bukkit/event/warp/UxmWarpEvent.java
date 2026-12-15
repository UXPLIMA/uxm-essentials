package com.uxplima.uxmessentials.api.bukkit.event.warp;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class UxmWarpEvent extends UxmPlayerEvent {

    private final String warpName;

    protected UxmWarpEvent(UUID actorId, String actorName, String warpName) {
        super(actorId, actorName);
        this.warpName = Objects.requireNonNull(warpName, "warpName");
    }

    public String getWarpName() {
        return warpName;
    }
}
