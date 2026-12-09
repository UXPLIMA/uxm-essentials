package com.uxplima.uxmessentials.shared.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

/**
 * Whether a player has ignored another with {@code /ignore} for everything, so the other's requests (a teleport
 * request, a trade) do not reach them either. The ignore lists belong to the messaging context, which binds this
 * once it wires; without messaging nobody ignores anybody. Read on the command thread from the list cache.
 */
@FunctionalInterface
public interface RequestIgnores {

    /** Nobody is ignored: what a server without the messaging module means. */
    RequestIgnores NONE = (owner, other) -> false;

    /** Whether {@code owner} ignores {@code other}, so a request from {@code other} is refused. */
    boolean ignores(PlayerRef owner, PlayerRef other);
}
