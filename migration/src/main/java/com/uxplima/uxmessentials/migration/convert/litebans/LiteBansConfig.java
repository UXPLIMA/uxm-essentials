package com.uxplima.uxmessentials.migration.convert.litebans;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.uxplima.uxmessentials.migration.convert.jdbc.JdbcConnection;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LiteBansConfig {

    private static final String H2_SUFFIX = ".mv.db";
    private static final String DEFAULT_PREFIX = "litebans_";
    private static final String LITEBANS_DIR = "LiteBans";

    private final Optional<String> jdbcUrl;
    private final String username;
    private final String password;
    private final String tablePrefix;
    private final Optional<Path> pluginsDir;

    public LiteBansConfig(
            Optional<String> jdbcUrl, String username, String password, String tablePrefix, Optional<Path> pluginsDir) {
        this.jdbcUrl = Objects.requireNonNull(jdbcUrl, "jdbcUrl").filter(url -> !url.isBlank());
        this.username = Objects.requireNonNull(username, "username");
        this.password = Objects.requireNonNull(password, "password");
        String prefix = Objects.requireNonNull(tablePrefix, "tablePrefix").strip();
        this.tablePrefix = prefix.isEmpty() ? DEFAULT_PREFIX : prefix;
        this.pluginsDir = Objects.requireNonNull(pluginsDir, "pluginsDir");
    }

    public String tablePrefix() {
        return tablePrefix;
    }

    public Optional<JdbcConnection> connection() {
        if (jdbcUrl.isPresent()) {
            return Optional.of(JdbcConnection.of(jdbcUrl.orElseThrow(), username, password));
        }
        return h2FileUrl().map(JdbcConnection::of);
    }

    Optional<String> h2FileUrl() {
        return h2DataFile().map(LiteBansConfig::readOnlyH2Url);
    }

    Optional<Path> h2DataFile() {
        Optional<Path> dir = pluginsDir.map(plugins -> plugins.resolve(LITEBANS_DIR));
        if (dir.isEmpty() || !Files.isDirectory(dir.orElseThrow())) {
            return Optional.empty();
        }
        try (Stream<Path> listing = Files.list(dir.orElseThrow())) {
            return listing.filter(LiteBansConfig::isH2File).findFirst();
        } catch (IOException unreadable) {
            return Optional.empty();
        }
    }

    private static boolean isH2File(Path file) {
        return Files.isRegularFile(file)
                && file.getFileName()
                        .toString()
                        .toLowerCase(java.util.Locale.ROOT)
                        .endsWith(H2_SUFFIX);
    }

    static String readOnlyH2Url(Path mvDbFile) {
        String full = mvDbFile.toAbsolutePath().toString();
        String base = full.substring(0, full.length() - H2_SUFFIX.length());
        return "jdbc:h2:file:" + base + ";ACCESS_MODE_DATA=r";
    }
}
