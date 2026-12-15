package com.uxplima.uxmessentials.shared.adapter.outbound.permission;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.shared.application.port.StoredPermissions.Answer;
import org.jspecify.annotations.NullMarked;

@NullMarked
interface NodeStore {

    Load prepare(UUID player, String node);

    @FunctionalInterface
    interface Load {

        CompletableFuture<Answer> run();
    }
}
