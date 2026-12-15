package com.uxplima.uxmessentials.kits.application.port;

import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface KitUnlockStore {

    boolean hasUnlocked(PlayerRef who, KitId kit);

    void markUnlocked(PlayerRef who, KitId kit);
}
