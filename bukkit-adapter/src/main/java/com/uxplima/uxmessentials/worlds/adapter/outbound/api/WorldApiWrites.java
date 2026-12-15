package com.uxplima.uxmessentials.worlds.adapter.outbound.api;

import java.util.Objects;

import com.uxplima.uxmessentials.worlds.adapter.WorldsServices;
import com.uxplima.uxmessentials.worlds.application.LoadWorld;
import com.uxplima.uxmessentials.worlds.application.UnloadWorld;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record WorldApiWrites(LoadWorld load, UnloadWorld unload) {

    public WorldApiWrites {
        Objects.requireNonNull(load, "load");
        Objects.requireNonNull(unload, "unload");
    }

    public static WorldApiWrites of(WorldsServices services) {
        Objects.requireNonNull(services, "services");
        return new WorldApiWrites(services.loadWorld(), services.unloadWorld());
    }
}
