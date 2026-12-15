package com.uxplima.uxmessentials.shared.application.port;

import java.util.UUID;

public interface KnownAccounts {

    boolean known(UUID player);
}
