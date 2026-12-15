package com.uxplima.uxmessentials.migration.convert.olzie;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.uxplima.uxmessentials.migration.convert.jdbc.JdbcConnection;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class OlziePlayerWarpsConfig {

    private static final String SQLITE_PREFIX = "jdbc:sqlite:";
    private static final String SQLITE_SUFFIX = ".db";
    private static final String OLZIE_DIR = "PlayerWarps";
    private static final String OLZIE_DATA_SUBDIR = "data";
    private static final String READ_ONLY_PARAM = "open_mode=1";

    private final Optional<String> jdbcUrl;
    private final String username;
    private final String password;
    private final Optional<Path> pluginsDir;

    public OlziePlayerWarpsConfig(
            Optional<String> jdbcUrl, String username, String password, Optional<Path> pluginsDir) {
        this.jdbcUrl = Objects.requireNonNull(jdbcUrl, "jdbcUrl").filter(url -> !url.isBlank());
        this.username = Objects.requireNonNull(username, "username");
        this.password = Objects.requireNonNull(password, "password");
        this.pluginsDir = Objects.requireNonNull(pluginsDir, "pluginsDir");
    }

    public Optional<JdbcConnection> connection() {
        if (jdbcUrl.isPresent()) {
            return Optional.of(configuredConnection(jdbcUrl.orElseThrow()));
        }
        return sqliteDataFile().map(OlziePlayerWarpsConfig::readOnlySqliteUrl).map(JdbcConnection::of);
    }

    private JdbcConnection configuredConnection(String url) {
        if (isSqlite(url)) {
            return JdbcConnection.of(readOnlySqliteUrl(url));
        }
        return JdbcConnection.of(url, username, password);
    }

    Optional<Path> sqliteDataFile() {
        Optional<Path> dir =
                pluginsDir.map(plugins -> plugins.resolve(OLZIE_DIR).resolve(OLZIE_DATA_SUBDIR));
        if (dir.isEmpty() || !Files.isDirectory(dir.orElseThrow())) {
            return Optional.empty();
        }
        try (Stream<Path> listing = Files.list(dir.orElseThrow())) {
            return listing.filter(OlziePlayerWarpsConfig::isSqliteFile).findFirst();
        } catch (IOException unreadable) {
            return Optional.empty();
        }
    }

    private static boolean isSqlite(String url) {
        return url.strip().toLowerCase(Locale.ROOT).startsWith(SQLITE_PREFIX);
    }

    private static boolean isSqliteFile(Path file) {
        return Files.isRegularFile(file)
                && file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(SQLITE_SUFFIX);
    }

    static String readOnlySqliteUrl(Path dbFile) {
        return SQLITE_PREFIX + "file:" + dbFile.toAbsolutePath() + "?" + READ_ONLY_PARAM;
    }

    static String readOnlySqliteUrl(String rawUrl) {
        if (rawUrl.contains("open_mode=")) {
            return rawUrl;
        }
        String body = rawUrl.substring(SQLITE_PREFIX.length());
        if (body.startsWith("file:")) {
            body = body.substring("file:".length());
        }
        String separator = body.contains("?") ? "&" : "?";
        return SQLITE_PREFIX + "file:" + body + separator + READ_ONLY_PARAM;
    }
}
