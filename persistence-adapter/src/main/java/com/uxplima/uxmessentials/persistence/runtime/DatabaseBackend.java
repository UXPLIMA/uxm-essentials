package com.uxplima.uxmessentials.persistence.runtime;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.Locale;

import javax.sql.DataSource;

import org.jooq.SQLDialect;
import org.jspecify.annotations.NullMarked;

@NullMarked
public enum DatabaseBackend {
    SQLITE("sqlite", "org.sqlite.JDBC", SQLDialect.SQLITE, true),

    MARIADB("mariadb", "org.mariadb.jdbc.Driver", SQLDialect.MYSQL, false),

    POSTGRES("postgresql", "org.postgresql.Driver", SQLDialect.POSTGRES, false);

    private final String jdbcSubprotocol;
    private final String driverClassName;
    private final SQLDialect dialect;
    private final boolean singleWriter;

    DatabaseBackend(String jdbcSubprotocol, String driverClassName, SQLDialect dialect, boolean singleWriter) {
        this.jdbcSubprotocol = jdbcSubprotocol;
        this.driverClassName = driverClassName;
        this.dialect = dialect;
        this.singleWriter = singleWriter;
    }

    public String jdbcSubprotocol() {
        return jdbcSubprotocol;
    }

    public String driverClassName() {
        return driverClassName;
    }

    public SQLDialect dialect() {
        return dialect;
    }

    public SQLDialect dialectOn(DataSource dataSource) {
        if (this != MARIADB) {
            return dialect;
        }
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData server = connection.getMetaData();
            String product = server.getDatabaseProductName() + " " + server.getDatabaseProductVersion();
            return product.toLowerCase(Locale.ROOT).contains("mariadb") ? SQLDialect.MARIADB : SQLDialect.MYSQL;
        } catch (SQLException failure) {
            throw new PersistenceException("could not ask the database whether it is MySQL or MariaDB", failure);
        }
    }

    public boolean isSingleWriter() {
        return singleWriter;
    }

    public static DatabaseBackend fromToken(String token) {
        return switch (token.trim().toLowerCase(Locale.ROOT)) {
            case "sqlite" -> SQLITE;
            case "mysql", "mariadb" -> MARIADB;
            case "postgres", "postgresql", "psql" -> POSTGRES;
            default ->
                throw new IllegalArgumentException(
                        "storage.type names no database: '" + token + "'. Write sqlite, mysql, mariadb or postgresql.");
        };
    }
}
