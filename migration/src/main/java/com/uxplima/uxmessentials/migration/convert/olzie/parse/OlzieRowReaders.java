package com.uxplima.uxmessentials.migration.convert.olzie.parse;

import com.uxplima.uxmessentials.migration.convert.jdbc.RowMapper;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class OlzieRowReaders {

    private OlzieRowReaders() {}

    public static RowMapper<OlzieWarpRow> warp() {
        return row -> new OlzieWarpRow(
                row.getLong("id"),
                row.getString("uuid"),
                row.getString("world"),
                row.getDouble("x"),
                row.getDouble("y"),
                row.getDouble("z"),
                row.getFloat("yaw"),
                row.getFloat("pitch"),
                row.getString("name"),
                row.getString("description"),
                row.getString("category"),
                row.getString("icon"),
                row.getLong("visits"),
                row.getLong("date"),
                row.getDouble("cost"),
                row.getString("password"),
                row.getInt("whitelist_enabled") != 0,
                row.getInt("locked") != 0);
    }

    public static RowMapper<OlziePlayerRow> playerRow() {
        return row -> new OlziePlayerRow(row.getLong("warp_id"), row.getString("player_uuid"));
    }

    public static RowMapper<OlzieBanRow> banRow() {
        return row -> new OlzieBanRow(
                row.getLong("warp_id"), row.getString("player_uuid"), row.getLong("time"), row.getString("reason"));
    }

    public static RowMapper<OlzieRatingRow> ratingRow() {
        return row -> new OlzieRatingRow(row.getLong("warp_id"), row.getString("uuid"), row.getInt("rate"));
    }

    public static RowMapper<OlzieVisitRow> visitRow() {
        return row -> new OlzieVisitRow(row.getLong("warp_id"), row.getInt("uniq"));
    }
}
