package com.uxplima.uxmessentials.holograms.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public record HologramCreated(HologramName name, PlayerRef creator, Position location) implements HologramEvent {

    public HologramCreated {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(creator, "creator");
        Objects.requireNonNull(location, "location");
    }
}
