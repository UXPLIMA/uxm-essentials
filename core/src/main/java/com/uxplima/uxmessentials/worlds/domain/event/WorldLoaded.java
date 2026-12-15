package com.uxplima.uxmessentials.worlds.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.worlds.domain.WorldName;

public record WorldLoaded(WorldName name) implements WorldEvent {
    public WorldLoaded {
        Objects.requireNonNull(name, "name");
    }
}
