package com.uxplima.uxmessentials.homes.application.port;

import com.uxplima.uxmessentials.homes.domain.HomeError;
import com.uxplima.uxmessentials.homes.domain.HomeSlot;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public interface SethomeGuard {

    Result<Unit, HomeError> check(PlayerRef owner, HomeSlot slot, Position at);
}
