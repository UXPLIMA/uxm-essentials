package com.uxplima.uxmessentials.warps.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.domain.WarpName;

public record WarpDeleted(WarpName name, PlayerRef removedBy) implements WarpEvent {

    public WarpDeleted {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(removedBy, "removedBy");
    }
}
