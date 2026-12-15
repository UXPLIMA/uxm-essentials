package com.uxplima.uxmessentials.shared.adapter.outbound.permission;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.plugin.RegisteredServiceProvider;

import com.uxplima.uxmessentials.shared.application.port.StoredPermissions.Answer;
import net.milkbowl.vault.permission.Permission;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class VaultNodeStore implements NodeStore {

    static final String SUPER_PERMS = "SuperPerms";

    private final Server server;
    private final Permission provider;

    private VaultNodeStore(Server server, Permission provider) {
        this.server = Objects.requireNonNull(server, "server");
        this.provider = Objects.requireNonNull(provider, "provider");
    }

    static @Nullable NodeStore of(Server server, RegisteredServiceProvider<?> registration) {
        if (!(registration.getProvider() instanceof Permission provider)
                || !provider.isEnabled()
                || SUPER_PERMS.equals(provider.getName())) {
            return null;
        }
        return new VaultNodeStore(server, provider);
    }

    @Override
    public Load prepare(UUID player, String node) {
        Objects.requireNonNull(node, "node");
        OfflinePlayer offline = server.getOfflinePlayer(Objects.requireNonNull(player, "player"));
        return () -> {
            if (offline.getName() == null) {
                return CompletableFuture.completedFuture(Answer.NO_SOURCE);
            }
            return CompletableFuture.completedFuture(
                    provider.playerHas((String) null, offline, node) ? Answer.HELD : Answer.NOT_HELD);
        };
    }
}
