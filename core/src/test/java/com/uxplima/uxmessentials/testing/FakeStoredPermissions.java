package com.uxplima.uxmessentials.testing;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.shared.application.port.StoredPermissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class FakeStoredPermissions implements StoredPermissions {

    private final Map<UUID, Answer> answers = new HashMap<>();
    private final Map<UUID, CompletableFuture<Answer>> held = new HashMap<>();

    public FakeStoredPermissions answer(PlayerRef player, Answer answer) {
        answers.put(player.uuid(), answer);
        return this;
    }

    public FakeStoredPermissions hold(PlayerRef player) {
        held.put(player.uuid(), new CompletableFuture<>());
        return this;
    }

    public void release(PlayerRef player, Answer answer) {
        CompletableFuture<Answer> waiting = held.remove(player.uuid());
        if (waiting == null) {
            throw new IllegalStateException(player.name() + " was not held");
        }
        waiting.complete(answer);
    }

    @Override
    public CompletableFuture<Answer> read(PlayerRef who, String node) {
        CompletableFuture<Answer> waiting = held.get(who.uuid());
        if (waiting != null) {
            return waiting;
        }
        return CompletableFuture.completedFuture(answers.getOrDefault(who.uuid(), Answer.NO_SOURCE));
    }
}
