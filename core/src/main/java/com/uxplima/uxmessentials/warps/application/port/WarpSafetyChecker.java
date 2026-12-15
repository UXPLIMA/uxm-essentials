package com.uxplima.uxmessentials.warps.application.port;

import com.uxplima.uxmessentials.shared.domain.Position;

public interface WarpSafetyChecker {

    boolean isSafe(Position position);
}
