package com.uxplima.uxmessentials.shared.application.port;

import com.uxplima.uxmessentials.shared.domain.Position;

public interface WorldGuardFlags {

    boolean supported();

    boolean deniesFlag(String flagName, Position where);
}
