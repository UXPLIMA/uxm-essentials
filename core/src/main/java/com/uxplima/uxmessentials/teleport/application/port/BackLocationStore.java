package com.uxplima.uxmessentials.teleport.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.domain.BackLocation;

public interface BackLocationStore {

    void capture(PlayerRef who, BackLocation location);

    Optional<BackLocation> current(PlayerRef who);

    void clear(PlayerRef who);
}
