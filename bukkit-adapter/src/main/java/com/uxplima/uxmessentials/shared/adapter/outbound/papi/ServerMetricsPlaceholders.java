package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.time.Duration;
import java.util.Optional;
import java.util.OptionalInt;

public interface ServerMetricsPlaceholders {

    int onlinePlayers();

    int maxPlayers();

    String minecraftVersion();

    Duration uptime();

    double[] tps();

    long ramUsedMb();

    long ramMaxMb();

    long ramFreeMb();

    String name();

    String motd();

    int worlds();

    OptionalInt worldEntities(String world);

    OptionalInt worldChunks(String world);

    OptionalInt worldPlayers(String world);

    Optional<WorldSky> worldSky(String world);

    record WorldSky(long time, boolean storming, boolean thundering) {}
}
