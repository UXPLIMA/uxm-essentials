package com.uxplima.uxmessentials.guard.application.port;

import java.util.List;
import java.util.Optional;

public interface GuardWorlds {

    List<String> loaded();

    Optional<Height> height(String world);

    record Height(int minY, int maxY) {}
}
