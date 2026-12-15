package com.uxplima.uxmessentials.kits.application.port;

import java.util.Set;
import java.util.UUID;

public interface PendingKitResets {

    String ALL = "*";

    void keep(UUID player, String kit);

    Set<String> take(UUID player);
}
