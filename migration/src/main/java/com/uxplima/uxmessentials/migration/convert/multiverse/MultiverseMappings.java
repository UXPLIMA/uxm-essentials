package com.uxplima.uxmessentials.migration.convert.multiverse;

import java.util.List;

import com.uxplima.uxmessentials.migration.MappingRow;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MultiverseMappings {

    private static final List<MappingRow> ROWS = List.of(
            new MappingRow("worlds.yml <world>", "ManagedWorld", "worlds", "MultiverseWorldMapper", "name"),
            new MappingRow("<world>.alias + auto-load", "ManagedWorld", "worlds", "MultiverseWorldMapper", "name"),
            new MappingRow(
                    "<world>.read-only.environment + read-only.seed + generator",
                    "WorldSpec",
                    "worlds",
                    "MultiverseWorldMapper",
                    "name"),
            new MappingRow(
                    "<world>.difficulty + pvp + gamemode + player-limit + entry-fee.amount",
                    "WorldSettings",
                    "worlds",
                    "MultiverseWorldMapper",
                    "name"),
            new MappingRow("<world>.spawn-location", "WorldSettings", "worlds", "MultiverseWorldMapper", "name"));

    private MultiverseMappings() {}

    public static List<MappingRow> rows() {
        return ROWS;
    }
}
