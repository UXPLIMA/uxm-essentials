package com.uxplima.uxmessentials.migration.convert.olzie;

import java.util.List;

import com.uxplima.uxmessentials.migration.MappingRow;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class OlziePlayerWarpsMappings {

    private static final List<MappingRow> ROWS = List.of(
            new MappingRow("playerwarps_warps", "PlayerWarp", "playerwarps", "OlzieWarpMapper", "name"),
            new MappingRow("playerwarps_rates", "RatingSummary", "playerwarps", "OlzieWarpMapper", "(warp, player)"),
            new MappingRow(
                    "playerwarps_warps_whitelisted",
                    "WarpWhitelist",
                    "playerwarps",
                    "OlzieWarpMapper",
                    "(warp, player)"),
            new MappingRow("playerwarps_warps_banned", "BanRecord", "playerwarps", "OlzieWarpMapper", "(warp, player)"),
            new MappingRow(
                    "playerwarps_warps_managers", "WarpMember", "playerwarps", "OlzieWarpMapper", "(warp, player)"),
            new MappingRow(
                    "playerwarps_players_favourite_warps",
                    "WarpFavourite",
                    "playerwarps",
                    "OlzieWarpMapper",
                    "(player, warp)"));

    private OlziePlayerWarpsMappings() {}

    public static List<MappingRow> rows() {
        return ROWS;
    }
}
