package com.uxplima.uxmessentials.playerstate.application.port;

import java.util.List;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface NearbyPlayers {

    void within(PlayerRef viewer, int radius, Consumer<List<Nearby>> onResolved);

    record Nearby(PlayerRef who, int distance) {}
}
