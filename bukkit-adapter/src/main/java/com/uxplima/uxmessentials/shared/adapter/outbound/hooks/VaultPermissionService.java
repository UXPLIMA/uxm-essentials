package com.uxplima.uxmessentials.shared.adapter.outbound.hooks;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.plugin.RegisteredServiceProvider;

import net.milkbowl.vault.permission.Permission;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class VaultPermissionService implements PermissionQuery {

    private final Server server;

    @Nullable private final Permission permission;

    VaultPermissionService(Server server) {
        this.server = Objects.requireNonNull(server, "server");
        RegisteredServiceProvider<Permission> registration =
                server.getServicesManager().getRegistration(Permission.class);
        this.permission = registration == null ? null : registration.getProvider();
    }

    @Override
    public boolean available() {
        return active() != null;
    }

    @Override
    public boolean inGroup(UUID player, String group) {
        Objects.requireNonNull(group, "group");
        Permission active = active();
        return active != null && active.playerInGroup(null, offline(player), group);
    }

    @Override
    public boolean has(UUID player, String node) {
        Objects.requireNonNull(node, "node");
        Permission active = active();
        return active != null && active.playerHas(null, offline(player), node);
    }

    @Override
    public boolean add(UUID player, String node) {
        Objects.requireNonNull(node, "node");
        Permission active = active();
        return active != null && active.playerAdd(null, offline(player), node);
    }

    @Override
    public boolean remove(UUID player, String node) {
        Objects.requireNonNull(node, "node");
        Permission active = active();
        return active != null && active.playerRemove(null, offline(player), node);
    }

    @Override
    public String primaryGroup(UUID player) {
        Permission active = active();
        if (active == null) {
            return "";
        }
        String group = active.getPrimaryGroup(null, offline(player));
        return group == null ? "" : group;
    }

    private @Nullable Permission active() {
        Permission resolved = this.permission;
        return resolved != null && resolved.isEnabled() ? resolved : null;
    }

    private OfflinePlayer offline(UUID player) {
        return server.getOfflinePlayer(Objects.requireNonNull(player, "player"));
    }
}
