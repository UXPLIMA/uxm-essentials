package com.uxplima.uxmessentials.shared.application.port;

import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface StoredPermissions {

    CompletableFuture<Answer> read(PlayerRef who, String node);

    enum Answer {
        HELD,
        NOT_HELD,
        NO_ANSWER,
        NO_SOURCE
    }
}
