package com.uxplima.uxmessentials.velocity.commandcontrol;

import java.util.Optional;
import java.util.UUID;

public interface ProxyGroupSource {

    Optional<String> groupOf(UUID who);

    static ProxyGroupSource empty() {
        return who -> Optional.empty();
    }
}
