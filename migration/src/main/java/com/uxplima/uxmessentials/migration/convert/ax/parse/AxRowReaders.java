package com.uxplima.uxmessentials.migration.convert.ax.parse;

import com.uxplima.uxmessentials.migration.convert.jdbc.RowMapper;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AxRowReaders {

    private AxRowReaders() {}

    public static RowMapper<AxPlayer> player() {
        return row -> new AxPlayer(row.getInt("id"), row.getString("uuid"), row.getString("name"));
    }

    public static RowMapper<AxWarpRow> warp() {
        return row -> new AxWarpRow(
                row.getInt("id"),
                row.getInt("owner_id"),
                row.getString("world"),
                row.getDouble("x"),
                row.getDouble("y"),
                row.getDouble("z"),
                row.getFloat("yaw"),
                row.getFloat("pitch"),
                row.getString("name"),
                row.getString("description"),
                row.getString("category"),
                row.getString("material"),
                row.getLong("created"),
                row.getString("currency"),
                row.getDouble("price"),
                row.getDouble("earned_money"),
                row.getInt("access"));
    }

    public static RowMapper<AxAccessRow> accessRow() {
        return row -> new AxAccessRow(row.getInt("warp_id"), row.getInt("player_id"), row.getLong("date"));
    }

    public static RowMapper<AxRatingRow> ratingRow() {
        return row -> new AxRatingRow(
                row.getInt("warp_id"), row.getInt("reviewer_id"), row.getInt("stars"), row.getLong("date"));
    }

    public static RowMapper<AxVisitRow> visitRow() {
        return row -> new AxVisitRow(row.getInt("warp_id"), row.getLong("total"), row.getLong("uniq"));
    }
}
