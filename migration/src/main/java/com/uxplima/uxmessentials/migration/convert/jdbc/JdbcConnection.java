package com.uxplima.uxmessentials.migration.convert.jdbc;

import java.util.Objects;
import java.util.Optional;

public record JdbcConnection(String url, Optional<String> username, Optional<String> password) {

    public JdbcConnection {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(password, "password");
        if (url.isBlank()) {
            throw new IllegalArgumentException("jdbc url must not be blank");
        }
    }

    public static JdbcConnection of(String url) {
        return new JdbcConnection(url, Optional.empty(), Optional.empty());
    }

    public static JdbcConnection of(String url, String username, String password) {
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(password, "password");
        if (username.isBlank()) {
            return of(url);
        }
        return new JdbcConnection(url, Optional.of(username), Optional.of(password));
    }
}
