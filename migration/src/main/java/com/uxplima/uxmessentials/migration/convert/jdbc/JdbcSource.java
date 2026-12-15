package com.uxplima.uxmessentials.migration.convert.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JdbcSource {

    private JdbcSource() {}

    public static <R> List<R> query(JdbcConnection details, String sql, RowMapper<R> mapper) throws SQLException {
        Objects.requireNonNull(details, "details");
        Objects.requireNonNull(sql, "sql");
        Objects.requireNonNull(mapper, "mapper");
        try (Connection connection = open(details);
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            List<R> mapped = new ArrayList<>();
            while (rows.next()) {
                mapped.add(mapper.map(rows));
            }
            return mapped;
        }
    }

    public static boolean canOpen(JdbcConnection details) {
        Objects.requireNonNull(details, "details");
        try (Connection connection = open(details)) {
            return connection.isValid(5);
        } catch (SQLException unreachable) {
            return false;
        }
    }

    private static Connection open(JdbcConnection details) throws SQLException {
        Connection connection = details.username().isPresent()
                ? DriverManager.getConnection(
                        details.url(),
                        details.username().orElseThrow(),
                        details.password().orElse(""))
                : DriverManager.getConnection(details.url());
        connection.setReadOnly(true);
        return connection;
    }
}
