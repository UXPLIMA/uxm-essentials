package com.uxplima.uxmessentials.migration.convert.litebans.parse;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

import com.uxplima.uxmessentials.migration.convert.jdbc.RowMapper;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class LiteBansRowReaders {

    private LiteBansRowReaders() {}

    public static RowMapper<LiteBansRow> punishment() {
        return row -> read(row, Optional.empty());
    }

    public static RowMapper<LiteBansRow> warning() {
        return row -> read(row, Optional.of(row.getBoolean("warned")));
    }

    public static RowMapper<LiteBansHistoryRow> history() {
        return row -> {
            @Nullable Timestamp date = row.getTimestamp("date");
            return new LiteBansHistoryRow(
                    stringOrEmpty(row.getString("uuid")),
                    row.getString("name"),
                    date == null ? Instant.EPOCH : date.toInstant());
        };
    }

    private static LiteBansRow read(ResultSet row, Optional<Boolean> warned) throws SQLException {
        return new LiteBansRow(
                stringOrEmpty(row.getString("uuid")),
                optional(row.getString("ip")),
                optional(row.getString("reason")),
                stringOrEmpty(row.getString("banned_by_uuid")),
                optional(row.getString("banned_by_name")),
                row.getLong("time"),
                row.getLong("until"),
                row.getBoolean("ipban"),
                row.getBoolean("ipban_wildcard"),
                row.getBoolean("active"),
                warned);
    }

    private static String stringOrEmpty(@Nullable String value) {
        return value == null ? "" : value;
    }

    private static Optional<String> optional(@Nullable String value) {
        return value == null || value.isBlank() ? Optional.empty() : Optional.of(value);
    }
}
