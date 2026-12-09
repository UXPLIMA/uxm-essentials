package com.uxplima.uxmessentials.warps.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.warps.domain.WarpName;

/**
 * A warp that already existed now points somewhere else: {@code /warp move}, or {@code /warp create} onto a name a
 * warp already has. The warp keeps its name, owner and creation time; only where it leads changed.
 *
 * @param name the name of the warp that moved
 * @param actor the player who moved it
 * @param location where the warp points now
 */
public record WarpMoved(WarpName name, PlayerRef actor, Position location) implements WarpEvent {

    public WarpMoved {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(location, "location");
    }
}
