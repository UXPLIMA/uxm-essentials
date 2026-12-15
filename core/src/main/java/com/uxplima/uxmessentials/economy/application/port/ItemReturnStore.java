package com.uxplima.uxmessentials.economy.application.port;

import java.util.Map;
import java.util.UUID;

public interface ItemReturnStore {

    void keep(UUID owner, Map<String, Integer> items);

    Map<String, Integer> takeAll(UUID owner);
}
