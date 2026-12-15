package com.uxplima.uxmessentials.migration.convert.live;

import java.util.List;

import com.uxplima.uxmessentials.migration.MappingRow;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LiveSourceMappings {

    private LiveSourceMappings() {}

    public static List<MappingRow> vaultRows() {
        return List.of(new MappingRow("balance", "Wallet", "economy", "VaultBalanceFeed", "uuid"));
    }

    public static List<MappingRow> playerPointsRows() {
        return List.of(new MappingRow("points", "Wallet", "economy", "PlayerPointsBalanceFeed", "uuid"));
    }
}
