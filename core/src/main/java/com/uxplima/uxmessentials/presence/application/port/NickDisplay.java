package com.uxplima.uxmessentials.presence.application.port;

import java.util.Optional;
import java.util.UUID;

public interface NickDisplay {

    void show(UUID player, Optional<String> nick);
}
