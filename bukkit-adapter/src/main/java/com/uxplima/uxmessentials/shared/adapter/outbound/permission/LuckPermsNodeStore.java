package com.uxplima.uxmessentials.shared.adapter.outbound.permission;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.shared.application.port.StoredPermissions.Answer;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class LuckPermsNodeStore implements NodeStore {

    private final Users users;

    LuckPermsNodeStore() {
        this(new LuckPermsUsers());
    }

    LuckPermsNodeStore(Users users) {
        this.users = Objects.requireNonNull(users, "users");
    }

    @Override
    public Load prepare(UUID player, String node) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(node, "node");
        return () -> users.knownName(player)
                .thenCompose(name -> name.isPresent()
                        ? users.grants(player, node)
                        : users.holdsOwnNodes(player)
                                .thenCompose(own -> own ? users.grants(player, node) : users.grantsNewcomers(node)))
                .thenApply(held -> held ? Answer.HELD : Answer.NOT_HELD);
    }

    interface Users {

        CompletableFuture<Optional<String>> knownName(UUID player);

        CompletableFuture<Boolean> holdsOwnNodes(UUID player);

        CompletableFuture<Boolean> grants(UUID player, String node);

        CompletableFuture<Boolean> grantsNewcomers(String node);
    }
}
