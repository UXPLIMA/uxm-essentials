package com.uxplima.uxmessentials.shared.application.hop.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface LocalWarmups {

    LocalWarmups NONE = who -> {};

    void supersede(PlayerRef who);
}
