package com.uxplima.uxmessentials.messaging.application.port;

import java.util.Set;
import java.util.UUID;

public interface SpyTargetStore {

    Set<UUID> load(UUID spy);

    void change(UUID spy, Set<UUID> added, Set<UUID> removed);
}
