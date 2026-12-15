package com.uxplima.uxmessentials.migration.adapter;

import java.util.Optional;

import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.uxmessentials.migration.convert.essentialsx.map.WorldNameResolver;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitWorldNameResolver implements WorldNameResolver {

    private final Server server;

    public BukkitWorldNameResolver(Server server) {
        this.server = java.util.Objects.requireNonNull(server, "server");
    }

    @Override
    public Optional<WorldRef> resolve(String name) {
        java.util.Objects.requireNonNull(name, "name");
        World world = server.getWorld(name);
        return world == null ? Optional.empty() : Optional.of(new WorldRef(world.getUID(), world.getName()));
    }
}
