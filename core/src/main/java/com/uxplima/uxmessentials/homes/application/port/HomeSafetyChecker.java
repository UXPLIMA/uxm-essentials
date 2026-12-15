package com.uxplima.uxmessentials.homes.application.port;

import com.uxplima.uxmessentials.shared.domain.Position;

public interface HomeSafetyChecker {

    boolean isUnsafe(Position at);
}
