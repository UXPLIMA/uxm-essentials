package com.uxplima.uxmessentials.security.application.port;

import java.time.Duration;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

@FunctionalInterface
public interface LockoutBan {

    boolean ban(PlayerRef target, Duration duration, String reason);

    LockoutBan NONE = (target, duration, reason) -> false;
}
