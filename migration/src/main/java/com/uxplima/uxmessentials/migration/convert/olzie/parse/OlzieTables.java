package com.uxplima.uxmessentials.migration.convert.olzie.parse;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class OlzieTables {

    public static final String SELECT_WARPS = """
            SELECT rowid AS id, uuid, world, x, y, z, yaw, pitch, name, description, category, icon,
                   visits, date, cost, password, whitelist_enabled, locked
            FROM playerwarps_warps""";

    public static final String SELECT_RATES = "SELECT warp_id, uuid, rate FROM playerwarps_rates";

    public static final String SELECT_WHITELIST = "SELECT warp_id, player_uuid FROM playerwarps_warps_whitelisted";

    public static final String SELECT_MANAGERS = "SELECT warp_id, player_uuid FROM playerwarps_warps_managers";

    public static final String SELECT_BANNED =
            "SELECT warp_id, player_uuid, time, reason FROM playerwarps_warps_banned";

    public static final String SELECT_FAVOURITES =
            "SELECT warp_id, player_uuid FROM playerwarps_players_favourite_warps";

    public static final String SELECT_VISITS = """
            SELECT warp_id, COUNT(DISTINCT player_uuid) AS uniq
            FROM playerwarps_warps_visits GROUP BY warp_id""";

    private OlzieTables() {}
}
