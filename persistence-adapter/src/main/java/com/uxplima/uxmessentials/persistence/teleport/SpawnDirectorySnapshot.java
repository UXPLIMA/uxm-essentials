package com.uxplima.uxmessentials.persistence.teleport;

import java.util.Map;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import com.uxplima.uxmessentials.teleport.domain.SpawnMirror;
import org.jspecify.annotations.Nullable;

record SpawnDirectorySnapshot(
        Map<UUID, Position> worlds,
        Map<String, Position> named,
        Map<UUID, SpawnMirror> mirrors,
        Map<String, Position> mains) {

    static final String NETWORK = "";

    SpawnDirectorySnapshot {
        worlds = Map.copyOf(worlds);
        named = Map.copyOf(named);
        mirrors = Map.copyOf(mirrors);
        mains = Map.copyOf(mains);
    }

    static String mainKey(@Nullable ServerScope scope) {
        return scope == null ? NETWORK : scope.value();
    }
}
