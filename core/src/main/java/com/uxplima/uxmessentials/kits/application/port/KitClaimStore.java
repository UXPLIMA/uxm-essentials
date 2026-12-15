package com.uxplima.uxmessentials.kits.application.port;

import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface KitClaimStore {

    boolean hasClaimed(PlayerRef who, KitId kit);

    void markClaimed(PlayerRef who, KitId kit);

    void reset(PlayerRef who, KitId kit);

    void resetAll(PlayerRef who);

    default boolean ready(PlayerRef who) {
        return true;
    }

    default CompletableFuture<Boolean> acquire(PlayerRef who, KitId kit) {
        return CompletableFuture.completedFuture(true);
    }

    default void release(PlayerRef who, KitId kit) {}
}
