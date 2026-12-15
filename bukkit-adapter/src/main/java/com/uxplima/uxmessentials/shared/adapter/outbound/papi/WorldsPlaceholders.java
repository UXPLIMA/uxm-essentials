package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Optional;

public interface WorldsPlaceholders {

    int managedCount();

    int loadedCount();

    Optional<String> defaultWorld();

    int defaultWorldPlayers();
}
