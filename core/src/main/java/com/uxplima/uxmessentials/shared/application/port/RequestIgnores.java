package com.uxplima.uxmessentials.shared.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

@FunctionalInterface
public interface RequestIgnores {

    RequestIgnores NONE = (owner, other) -> false;

    boolean ignores(PlayerRef owner, PlayerRef other);
}
