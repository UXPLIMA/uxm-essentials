package com.uxplima.uxmessentials.kits.application.port;

import com.uxplima.uxmessentials.kits.domain.KitId;

public interface KitStockStore {

    boolean tryConsume(KitId kit, int limit);

    void release(KitId kit);

    long claimed(KitId kit);
}
