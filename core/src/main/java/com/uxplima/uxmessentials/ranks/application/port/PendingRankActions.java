package com.uxplima.uxmessentials.ranks.application.port;

import java.util.List;
import java.util.UUID;

public interface PendingRankActions {

    void keep(UUID player, List<String> lines);

    List<String> take(UUID player);
}
