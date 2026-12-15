package com.uxplima.uxmessentials.shared.adapter.outbound.permission;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.PermissionHolder;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.types.InheritanceNode;
import net.luckperms.api.query.QueryOptions;
import net.luckperms.api.util.Tristate;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class LuckPermsUsers implements LuckPermsNodeStore.Users {

    private final LuckPerms luckPerms;

    LuckPermsUsers() {
        this.luckPerms = LuckPermsProvider.get();
    }

    @Override
    public CompletableFuture<Optional<String>> knownName(UUID player) {
        return luckPerms
                .getUserManager()
                .lookupUsername(Objects.requireNonNull(player, "player"))
                .thenApply(Optional::ofNullable);
    }

    @Override
    public CompletableFuture<Boolean> grants(UUID player, String node) {
        Objects.requireNonNull(node, "node");
        return luckPerms
                .getUserManager()
                .loadUser(Objects.requireNonNull(player, "player"))
                .thenApply(user -> grants(user, node));
    }

    @Override
    public CompletableFuture<Boolean> holdsOwnNodes(UUID player) {
        return luckPerms
                .getUserManager()
                .loadUser(Objects.requireNonNull(player, "player"))
                .thenApply(user -> user.getNodes().stream().anyMatch(held -> !joinedIntoDefault(held)));
    }

    private static boolean joinedIntoDefault(Node held) {
        return held instanceof InheritanceNode parent && parent.getGroupName().equals("default");
    }

    @Override
    public CompletableFuture<Boolean> grantsNewcomers(String node) {
        Objects.requireNonNull(node, "node");
        Group joinedInto = luckPerms.getGroupManager().getGroup("default");
        return CompletableFuture.completedFuture(joinedInto != null && grants(joinedInto, node));
    }

    private static boolean grants(PermissionHolder holder, String node) {
        QueryOptions everywhere = QueryOptions.nonContextual();
        if (holder.getCachedData().getPermissionData(everywhere).checkPermission(node) == Tristate.TRUE) {
            return true;
        }
        return holder.resolveInheritedNodes(everywhere).stream()
                .anyMatch(held -> held.getKey().equals(node) && held.getValue());
    }
}
