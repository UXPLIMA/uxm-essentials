package com.uxplima.uxmessentials.persistence.runtime;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.flywaydb.core.api.logging.LogFactory;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FlywayMigrationRunner {

    private final DataSource dataSource;
    private final DatabaseBackend backend;
    private final String tablePrefix;

    private static final String BARE_MARKER_TABLE = "homes";

    public FlywayMigrationRunner(DataSource dataSource, DatabaseBackend backend, String tablePrefix) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
        this.backend = Objects.requireNonNull(backend, "backend");
        this.tablePrefix = Objects.requireNonNull(tablePrefix, "tablePrefix");
    }

    public static String historyTable(String tablePrefix) {
        return tablePrefix + "flyway_schema_history";
    }

    public static String initSql(DatabaseBackend backend) {
        return backend == DatabaseBackend.MARIADB
                ? "SET SESSION sql_mode = CONCAT_WS(',', NULLIF(@@SESSION.sql_mode, ''), 'ANSI_QUOTES')"
                : "";
    }

    public void migrate(List<String> locations) {
        Objects.requireNonNull(locations, "locations");
        refuseAPrefixOverBareTables();
        String[] resolved = resolvedLocations(backend, locations).toArray(String[]::new);
        FluentConfiguration configuration = Flyway.configure(getClass().getClassLoader())
                .dataSource(dataSource)
                .locations(resolved)
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .initSql(initSql(backend))
                .placeholders(Map.of("prefix", tablePrefix))
                .table(historyTable(tablePrefix));
        try {
            Flyway flyway = configuration.load();
            LogFactory.setLogCreator(new QuietFlywayLog());
            flyway.repair();
            flyway.migrate();
        } catch (FlywayException cause) {
            throw new PersistenceException("database migration failed for locations " + locations, cause);
        }
    }

    public static List<String> resolvedLocations(DatabaseBackend backend, List<String> locations) {
        List<String> resolved =
                new ArrayList<>(locations.isEmpty() ? List.of("classpath:db/migration") : prefix(locations));
        vendorLocation(backend).ifPresent(resolved::add);
        return List.copyOf(resolved);
    }

    public static Optional<String> vendorLocation(DatabaseBackend backend) {
        return switch (backend) {
            case MARIADB -> Optional.of("classpath:db/vendor/mariadb");
            case POSTGRES -> Optional.of("classpath:db/vendor/postgresql");
            case SQLITE -> Optional.empty();
        };
    }

    private void refuseAPrefixOverBareTables() {
        if (tablePrefix.isEmpty()) {
            return;
        }
        Set<String> tables = tableNames();
        if (!tables.contains(historyTable(tablePrefix).toLowerCase(Locale.ROOT))
                && tables.contains(historyTable(""))
                && tables.contains(BARE_MARKER_TABLE)) {
            throw new PersistenceException("storage.table-prefix is '" + tablePrefix + "', and this database already"
                    + " holds uxmEssentials tables without a prefix. Write table-prefix = \"\" to keep using them.");
        }
    }

    private Set<String> tableNames() {
        Set<String> names = new HashSet<>();
        try (Connection connection = dataSource.getConnection();
                ResultSet rows = connection
                        .getMetaData()
                        .getTables(connection.getCatalog(), connection.getSchema(), "%", new String[] {"TABLE"})) {
            while (rows.next()) {
                names.add(rows.getString("TABLE_NAME").toLowerCase(Locale.ROOT));
            }
        } catch (SQLException unreadable) {
            throw new PersistenceException("could not list the tables of the database", unreadable);
        }
        return names;
    }

    private static List<String> prefix(List<String> locations) {
        return locations.stream()
                .map(location -> location.startsWith("classpath:") ? location : "classpath:" + location)
                .toList();
    }
}
