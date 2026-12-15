package com.uxplima.uxmessentials.migration.convert.ax.parse;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AxTables {

    public static final String SELECT_PLAYERS = "SELECT id, uuid, name FROM axplayerwarps_players";

    public static final String SELECT_WARPS = """
            SELECT w.id AS id, w.owner_id AS owner_id, wo.world AS world,
                   w.x AS x, w.y AS y, w.z AS z, w.yaw AS yaw, w.pitch AS pitch,
                   w.name AS name, w.description AS description, c.category AS category,
                   m.material AS material, w.created AS created, cur.currency AS currency,
                   w.price AS price, w.earned_money AS earned_money, w.access AS access
            FROM axplayerwarps_warps w
            LEFT JOIN axplayerwarps_worlds wo ON w.world_id = wo.id
            LEFT JOIN axplayerwarps_categories c ON w.category_id = c.id
            LEFT JOIN axplayerwarps_materials m ON w.icon_id = m.id
            LEFT JOIN axplayerwarps_currencies cur ON w.currency_id = cur.id""";

    public static final String SELECT_RATINGS = "SELECT reviewer_id, warp_id, stars, date FROM axplayerwarps_ratings";

    public static final String SELECT_WHITELIST = "SELECT player_id, warp_id, date FROM axplayerwarps_whitelisted";

    public static final String SELECT_BLACKLIST = "SELECT player_id, warp_id, date FROM axplayerwarps_blacklisted";

    public static final String SELECT_FAVOURITES = "SELECT player_id, warp_id, date FROM axplayerwarps_favorites";

    public static final String SELECT_VISITS = """
            SELECT warp_id, COUNT(*) AS total, COUNT(DISTINCT visitor_id) AS uniq
            FROM axplayerwarps_visits GROUP BY warp_id""";

    private AxTables() {}
}
