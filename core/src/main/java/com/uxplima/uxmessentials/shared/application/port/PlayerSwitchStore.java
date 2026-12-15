package com.uxplima.uxmessentials.shared.application.port;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

public interface PlayerSwitchStore {

    record Switch(boolean on, long changedAtMillis) {}

    Map<String, Switch> load(UUID player, Set<String> names);

    void save(UUID player, Map<String, Switch> switches);
}
