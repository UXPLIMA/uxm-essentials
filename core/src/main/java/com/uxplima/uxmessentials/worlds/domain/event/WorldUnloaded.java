package com.uxplima.uxmessentials.worlds.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.worlds.domain.WorldName;

public record WorldUnloaded(WorldName name) implements WorldEvent {
    public WorldUnloaded {
        Objects.requireNonNull(name, "name");
    }
}
