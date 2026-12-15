package com.uxplima.uxmessentials.migration.convert.athelion;

import java.util.List;

import com.uxplima.uxmessentials.migration.MappingRow;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AthelionPlayerWarpsMappings {

    private static final List<MappingRow> ROWS = List.of(
            new MappingRow("data.yml warps.<id>", "PlayerWarp", "playerwarps", "AthelionWarpMapper", "name"),
            new MappingRow(
                    "warps.<id>.ratings+reviewers",
                    "RatingSummary",
                    "playerwarps",
                    "AthelionWarpMapper",
                    "(warp, player)"),
            new MappingRow(
                    "warps.<id>.blocked-players", "BanRecord", "playerwarps", "AthelionWarpMapper", "(warp, player)"));

    private AthelionPlayerWarpsMappings() {}

    public static List<MappingRow> rows() {
        return ROWS;
    }
}
