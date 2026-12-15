package com.uxplima.uxmessentials.warps.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.warps.domain.WarpName;

public record WarpMoved(WarpName name, PlayerRef actor, Position location) implements WarpEvent {

    public WarpMoved {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(location, "location");
    }
}
