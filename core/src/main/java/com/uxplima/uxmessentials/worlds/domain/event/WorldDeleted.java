package com.uxplima.uxmessentials.worlds.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.worlds.domain.WorldName;

public record WorldDeleted(WorldName name) implements WorldEvent {
    public WorldDeleted {
        Objects.requireNonNull(name, "name");
    }
}
