package com.uxplima.uxmessentials.worlds.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.worlds.domain.WorldName;

public record WorldAdopted(WorldName name) implements WorldEvent {
    public WorldAdopted {
        Objects.requireNonNull(name, "name");
    }
}
