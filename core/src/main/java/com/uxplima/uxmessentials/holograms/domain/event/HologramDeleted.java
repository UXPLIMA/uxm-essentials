package com.uxplima.uxmessentials.holograms.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record HologramDeleted(HologramName name, PlayerRef removedBy) implements HologramEvent {

    public HologramDeleted {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(removedBy, "removedBy");
    }
}
