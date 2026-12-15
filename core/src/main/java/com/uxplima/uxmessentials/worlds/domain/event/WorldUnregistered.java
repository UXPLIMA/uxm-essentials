package com.uxplima.uxmessentials.worlds.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.worlds.domain.WorldName;

public record WorldUnregistered(WorldName name) implements WorldEvent {
    public WorldUnregistered {
        Objects.requireNonNull(name, "name");
    }
}
