package com.uxplima.uxmessentials.shared.application.port;

import java.util.Map;
import java.util.UUID;

public interface PlayerDataRepository {

    Map<String, String> loadAll(UUID player);

    void upsert(UUID player, String key, String value);

    void delete(UUID player, String key);
}
