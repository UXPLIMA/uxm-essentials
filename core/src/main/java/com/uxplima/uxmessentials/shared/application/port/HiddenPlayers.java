package com.uxplima.uxmessentials.shared.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

/**
 * Whether a player on this server is vanished from another who may not see them, so a command aimed at them by
 * name answers as if they were offline. The vanish context binds this once it wires; without vanish nobody is
 * hidden. Memory only.
 */
@FunctionalInterface
public interface HiddenPlayers {

    /** Nobody is hidden: what a server without the vanish module means. */
    HiddenPlayers NONE = (target, viewer) -> false;

    /** Whether {@code target}, online here, is hidden from {@code viewer}. A player is never hidden from themselves. */
    boolean hides(PlayerRef target, PlayerRef viewer);
}
