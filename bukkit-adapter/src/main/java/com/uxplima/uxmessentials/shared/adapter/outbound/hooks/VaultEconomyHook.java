package com.uxplima.uxmessentials.shared.adapter.outbound.hooks;

import org.bukkit.Server;

import com.uxplima.uxmlib.hook.Integration;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VaultEconomyHook implements Integration<EconomyQuery> {

    private static final String PLUGIN_NAME = "Vault";

    @Override
    public String pluginName() {
        return PLUGIN_NAME;
    }

    @Override
    public Class<EconomyQuery> capability() {
        return EconomyQuery.class;
    }

    @Override
    public EconomyQuery whenAbsent() {
        return EconomyQuery.ABSENT;
    }

    @Override
    public EconomyQuery whenPresent(Server server) {
        return new VaultEconomyService(server);
    }
}
