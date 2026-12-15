package com.uxplima.uxmessentials.migration.convert.ax;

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
public final class AxPlayerWarpsConfig {

    private static final String H2_SUFFIX = ".mv.db";
    private static final String AX_DIR = "AxPlayerWarps";

    private final Optional<String> jdbcUrl;
    private final String username;
    private final String password;
    private final Optional<Path> pluginsDir;

    public AxPlayerWarpsConfig(Optional<String> jdbcUrl, String username, String password, Optional<Path> pluginsDir) {
        this.jdbcUrl = Objects.requireNonNull(jdbcUrl, "jdbcUrl").filter(url -> !url.isBlank());
        this.username = Objects.requireNonNull(username, "username");
        this.password = Objects.requireNonNull(password, "password");
        this.pluginsDir = Objects.requireNonNull(pluginsDir, "pluginsDir");
    }

    public Optional<JdbcConnection> connection() {
        if (jdbcUrl.isPresent()) {
            return Optional.of(JdbcConnection.of(jdbcUrl.orElseThrow(), username, password));
        }
        return h2DataFile().map(AxPlayerWarpsConfig::readOnlyH2Url).map(JdbcConnection::of);
    }

    Optional<Path> h2DataFile() {
        Optional<Path> dir = pluginsDir.map(plugins -> plugins.resolve(AX_DIR));
        if (dir.isEmpty() || !Files.isDirectory(dir.orElseThrow())) {
            return Optional.empty();
        }
        try (Stream<Path> listing = Files.list(dir.orElseThrow())) {
            return listing.filter(AxPlayerWarpsConfig::isH2File).findFirst();
        } catch (IOException unreadable) {
            return Optional.empty();
        }
    }

    private static boolean isH2File(Path file) {
        return Files.isRegularFile(file)
                && file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(H2_SUFFIX);
    }

    static String readOnlyH2Url(Path mvDbFile) {
        String full = mvDbFile.toAbsolutePath().toString();
        String base = full.substring(0, full.length() - H2_SUFFIX.length());
        return "jdbc:h2:file:" + base + ";ACCESS_MODE_DATA=r";
    }
}
