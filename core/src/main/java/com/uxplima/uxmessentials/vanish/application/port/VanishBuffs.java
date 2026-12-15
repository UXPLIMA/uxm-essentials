package com.uxplima.uxmessentials.vanish.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface VanishBuffs {

    void apply(PlayerRef who);

    void clear(PlayerRef who);

    default void settle(PlayerRef who) {}
}
