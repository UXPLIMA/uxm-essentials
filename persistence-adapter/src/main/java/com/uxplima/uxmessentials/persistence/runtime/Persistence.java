package com.uxplima.uxmessentials.persistence.runtime;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.health.RepairableHealthCheck;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Dialect;
import com.uxplima.uxmlib.storage.sql.StorageCopy;
import com.zaxxer.hikari.HikariDataSource;
import org.jooq.DSLContext;
import org.jooq.Record1;
import org.jooq.impl.DSL;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class Persistence implements AutoCloseable {

    private final HikariDataSource dataSource;
    private final DSLContext dsl;
    private final DatabaseBackend backend;
    private final String tablePrefix;

    private Persistence(HikariDataSource dataSource, DSLContext dsl, DatabaseBackend backend, String tablePrefix) {
        this.dataSource = dataSource;
        this.dsl = dsl;
        this.backend = backend;
        this.tablePrefix = tablePrefix;
    }

    public static Persistence open(ConfigStore config, Path dataFolder, List<String> migrationLocations, Logger log) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(migrationLocations, "migrationLocations");
        Objects.requireNonNull(log, "log");
        DatabaseSettings settings = new DatabaseSettings(config, dataFolder);
        DatabaseBackend backend = settings.backend();
        settings.unknownType()
                .ifPresent(word -> log.warn(
                        "storage.type '{}' names no database. This server has run on its SQLite file under that word,"
                                + " so it keeps doing so: write sqlite to say it, or mysql, mariadb or postgresql.",
                        word));
        String tablePrefix = settings.tablePrefix();
        HikariDataSource dataSource = DataSourceFactory.create(settings);
        try {
            if (backend != DatabaseBackend.SQLITE && settings.copyFromFile()) {
                migrateFillingFromFile(config, dataFolder, dataSource, backend, tablePrefix, migrationLocations, log);
            } else {
                new FlywayMigrationRunner(dataSource, backend, tablePrefix).migrate(migrationLocations);
            }
        } catch (RuntimeException cause) {
            dataSource.close();
            throw cause;
        }
        log.info("persistence opened on {} backend", backend.jdbcSubprotocol());
        return new Persistence(
                dataSource,
                DslContextProvider.create(dataSource, backend.dialectOn(dataSource), tablePrefix),
                backend,
                tablePrefix);
    }

    private static void migrateFillingFromFile(
            ConfigStore config,
            Path dataFolder,
            HikariDataSource target,
            DatabaseBackend backend,
            String tablePrefix,
            List<String> migrationLocations,
            Logger log) {
        FlywayMigrationRunner targetMigrations = new FlywayMigrationRunner(target, backend, tablePrefix);
        DatabaseSettings local = new DatabaseSettings(new LocalOnly(config), dataFolder);
        Path file = local.sqliteFile();
        if (!Files.isRegularFile(file)) {
            targetMigrations.migrate(migrationLocations);
            log.warn("storage.copy-from-file found no {} to copy from", file.getFileName());
            return;
        }
        Database into = Database.adopt(target, Dialect.fromJdbcUrl("jdbc:" + backend.jdbcSubprotocol() + ":"));
        try (HikariDataSource source = DataSourceFactory.create(local)) {
            new FlywayMigrationRunner(source, DatabaseBackend.SQLITE, tablePrefix).migrate(migrationLocations);
            Database from = Database.adopt(source, Dialect.SQLITE);
            boolean fresh = Collections.disjoint(
                    StorageCopy.tablesUnder(from, tablePrefix), StorageCopy.tablesUnder(into, tablePrefix));
            targetMigrations.migrate(migrationLocations);
            if (!fresh) {
                log.info("storage.copy-from-file copied nothing: the tables were in the database before this start."
                        + " Set it to false.");
                return;
            }
            StorageCopy.Copied copied = StorageCopy.refill(from, into, tablePrefix);
            log.info(
                    "storage.copy-from-file copied {} rows from {}. Set it to false.",
                    copied.total(),
                    file.getFileName());
        } catch (StorageCopy.Refused refused) {
            log.warn(
                    "storage.copy-from-file copied nothing ({} on {}); see the storage page",
                    refused.reason(),
                    refused.table());
        }
    }

    public DSLContext dsl() {
        return dsl;
    }

    public Database database() {
        return Database.adopt(dataSource, Dialect.fromJdbcUrl("jdbc:" + backend.jdbcSubprotocol() + ":"));
    }

    public String table(String name) {
        return tablePrefix + Objects.requireNonNull(name, "name");
    }

    public DatabaseBackend backend() {
        return backend;
    }

    public RepairableHealthCheck integrityCheck(java.util.function.Predicate<String> worldExists) {
        return new PersistenceIntegrityHealthCheck(dsl, worldExists, tablePrefix);
    }

    public Probe probe() {
        try {
            Integer one = dsl.selectOne().fetchOne(0, Integer.class);
            boolean reachable = one != null && one == 1;
            return new Probe(reachable, backend.jdbcSubprotocol(), appliedVersion());
        } catch (RuntimeException unreachable) {
            return new Probe(false, backend.jdbcSubprotocol(), Optional.empty());
        }
    }

    private Optional<String> appliedVersion() {
        try {
            Record1<Object> row = dsl.select(DSL.field("version"))
                    .from(DSL.table(DSL.name(FlywayMigrationRunner.historyTable(""))))
                    .where(DSL.field("success").eq(true))
                    .and(DSL.field("version").isNotNull())
                    .orderBy(DSL.field("installed_rank").desc())
                    .limit(1)
                    .fetchOne();
            Object version = row == null ? null : row.value1();
            return Optional.ofNullable(version).map(Object::toString);
        } catch (RuntimeException noHistoryTable) {
            return Optional.empty();
        }
    }

    public record Probe(boolean reachable, String backend, Optional<String> schemaVersion) {
        public Probe {
            Objects.requireNonNull(backend, "backend");
            Objects.requireNonNull(schemaVersion, "schemaVersion");
        }
    }

    @Override
    public void close() {
        dataSource.close();
    }

    private record LocalOnly(ConfigStore config) implements ConfigStore {

        @Override
        public boolean getBoolean(String path, boolean fallback) {
            return path.equals("storage.local-only") || config.getBoolean(path, fallback);
        }

        @Override
        public String getString(String path, String fallback) {
            return config.getString(path, fallback);
        }

        @Override
        public int getInt(String path, int fallback) {
            return config.getInt(path, fallback);
        }
    }
}
