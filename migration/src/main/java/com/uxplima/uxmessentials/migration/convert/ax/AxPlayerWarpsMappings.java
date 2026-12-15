package com.uxplima.uxmessentials.migration.convert.ax;

import java.util.List;

import com.uxplima.uxmessentials.migration.MappingRow;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AxPlayerWarpsMappings {

    private static final List<MappingRow> ROWS = List.of(
            new MappingRow("axplayerwarps_warps", "PlayerWarp", "playerwarps", "AxWarpMapper", "name"),
            new MappingRow("axplayerwarps_ratings", "RatingSummary", "playerwarps", "AxWarpMapper", "(warp, player)"),
            new MappingRow(
                    "axplayerwarps_whitelisted", "WarpWhitelist", "playerwarps", "AxWarpMapper", "(warp, player)"),
            new MappingRow("axplayerwarps_blacklisted", "BanRecord", "playerwarps", "AxWarpMapper", "(warp, player)"),
            new MappingRow("axplayerwarps_favorites", "WarpFavourite", "playerwarps", "AxWarpMapper", "(player, warp)"),
            new MappingRow("axplayerwarps_visits", "VisitSummary", "playerwarps", "AxWarpMapper", "warp"));

    private AxPlayerWarpsMappings() {}

    public static List<MappingRow> rows() {
        return ROWS;
    }
}
