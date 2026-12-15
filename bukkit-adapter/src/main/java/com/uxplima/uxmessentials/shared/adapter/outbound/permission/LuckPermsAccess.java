package com.uxplima.uxmessentials.shared.adapter.outbound.permission;

import java.util.Objects;

import org.bukkit.Server;
import org.bukkit.plugin.Plugin;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LuckPermsAccess {

    public static final String PLUGIN = "LuckPerms";

    private LuckPermsAccess() {}

    public static boolean isPresent(Server server) {
        Objects.requireNonNull(server, "server");
        Plugin plugin = server.getPluginManager().getPlugin(PLUGIN);
        return plugin != null && plugin.isEnabled();
    }
}
