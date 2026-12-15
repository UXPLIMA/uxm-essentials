package com.uxplima.uxmessentials.vanish.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;

public interface VanishLevelResolver {

    VanishLevel useLevel(PlayerRef who);

    int seeLevel(PlayerRef who);
}
