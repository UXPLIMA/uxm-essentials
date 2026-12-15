package com.uxplima.uxmessentials.api.bukkit.event.world;

import java.util.Objects;

import com.uxplima.uxmessentials.api.bukkit.event.UxmEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class UxmWorldEvent extends UxmEvent {

    private final String worldName;

    protected UxmWorldEvent(String worldName) {
        this.worldName = Objects.requireNonNull(worldName, "worldName");
    }

    public String getWorldName() {
        return worldName;
    }
}
