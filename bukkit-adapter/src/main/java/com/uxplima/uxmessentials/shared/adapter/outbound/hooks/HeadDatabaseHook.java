package com.uxplima.uxmessentials.shared.adapter.outbound.hooks;

import java.util.Objects;

import org.bukkit.Server;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.hook.Integration;
import com.uxplima.uxmlib.menu.providers.HeadQuery;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HeadDatabaseHook implements Integration<HeadQuery> {

    private static final String PLUGIN_NAME = "HeadDatabase";

    private final Logger log;

    public HeadDatabaseHook(Logger log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public String pluginName() {
        return PLUGIN_NAME;
    }

    @Override
    public Class<HeadQuery> capability() {
        return HeadQuery.class;
    }

    @Override
    public HeadQuery whenAbsent() {
        return HeadQuery.NONE;
    }

    @Override
    public HeadQuery whenPresent(Server server) {
        Objects.requireNonNull(server, "server");
        return new HeadDatabaseService(log);
    }

    @Override
    public boolean isPresent(Server server) {
        Objects.requireNonNull(server, "server");
        return server.getPluginManager().isPluginEnabled(PLUGIN_NAME) && HeadDatabaseService.headDatabaseLoadable();
    }
}
