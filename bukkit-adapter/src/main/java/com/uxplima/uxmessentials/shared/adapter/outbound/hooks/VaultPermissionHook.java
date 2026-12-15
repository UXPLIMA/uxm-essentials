package com.uxplima.uxmessentials.shared.adapter.outbound.hooks;

import org.bukkit.Server;

import com.uxplima.uxmlib.hook.Integration;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VaultPermissionHook implements Integration<PermissionQuery> {

    private static final String PLUGIN_NAME = "Vault";

    @Override
    public String pluginName() {
        return PLUGIN_NAME;
    }

    @Override
    public Class<PermissionQuery> capability() {
        return PermissionQuery.class;
    }

    @Override
    public PermissionQuery whenAbsent() {
        return PermissionQuery.ABSENT;
    }

    @Override
    public PermissionQuery whenPresent(Server server) {
        return new VaultPermissionService(server);
    }
}
