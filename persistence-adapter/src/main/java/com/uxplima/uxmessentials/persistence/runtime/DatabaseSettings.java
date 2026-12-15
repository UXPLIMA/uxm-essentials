package com.uxplima.uxmessentials.persistence.runtime;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmlib.config.DataFiles;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DatabaseSettings {

    private static final String SQLITE_FILE_NAME = "uxmessentials.db";

    private static final java.util.regex.Pattern PREFIX = java.util.regex.Pattern.compile("[A-Za-z0-9_]{0,15}");

    private final ConfigStore config;
    private final Path dataFolder;

    public DatabaseSettings(ConfigStore config, Path dataFolder) {
        this.config = Objects.requireNonNull(config, "config");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
    }

    public DatabaseBackend backend() {
        if (config.getBoolean("storage.local-only", false)) {
            return DatabaseBackend.SQLITE;
        }
        String written = typeWritten();
        try {
            return DatabaseBackend.fromToken(written);
        } catch (IllegalArgumentException namesNone) {
            if (Files.isRegularFile(sqliteFile())) {
                return DatabaseBackend.SQLITE;
            }
            throw namesNone;
        }
    }

    private String typeWritten() {
        return config.getString("storage.type", config.getString("storage.backend", "sqlite"));
    }

    public Optional<String> unknownType() {
        String written = typeWritten();
        try {
            DatabaseBackend.fromToken(written);
            return Optional.empty();
        } catch (IllegalArgumentException namesNone) {
            return Optional.of(written);
        }
    }

    public String tablePrefix() {
        String prefix = config.getString("storage.table-prefix", "");
        if (!PREFIX.matcher(prefix).matches()) {
            throw new IllegalArgumentException("storage.table-prefix may hold only letters, digits and underscores,"
                    + " at most 15 of them, got '" + prefix + "'");
        }
        return prefix;
    }

    public boolean copyFromFile() {
        return config.getBoolean("storage.copy-from-file", false);
    }

    public Path sqliteFile() {
        String name = config.getString("storage.file", SQLITE_FILE_NAME);
        return DataFiles.resolve(dataFolder, name);
    }

    public String host() {
        return config.getString("storage.host", "localhost");
    }

    public int port() {
        int standard = backend() == DatabaseBackend.POSTGRES ? 5432 : 3306;
        int written = config.getInt("storage.port", 0);
        return written > 0 ? written : standard;
    }

    public String database() {
        return config.getString("storage.database", "uxmessentials");
    }

    public String username() {
        return config.getString("storage.username", "uxmessentials");
    }

    public String password() {
        return config.getString("storage.password", "");
    }

    public int readPoolSize() {
        return Math.max(1, config.getInt("storage.pool-size", config.getInt("storage.read-pool-size", 8)));
    }

    public int connectionTimeoutMillis() {
        return Math.max(1000, config.getInt("storage.connection-timeout-ms", 5000));
    }
}
