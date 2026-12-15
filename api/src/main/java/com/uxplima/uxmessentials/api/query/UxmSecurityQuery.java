package com.uxplima.uxmessentials.api.query;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmSecurityStatus;

public interface UxmSecurityQuery {

    CompletableFuture<UxmSecurityStatus> of(UUID playerId);

    boolean isLockedOut(UUID playerId);
}
