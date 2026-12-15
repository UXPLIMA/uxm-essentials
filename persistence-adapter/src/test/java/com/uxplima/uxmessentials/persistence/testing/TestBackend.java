package com.uxplima.uxmessentials.persistence.testing;

import java.util.Arrays;
import java.util.Locale;

import com.uxplima.uxmessentials.persistence.runtime.DatabaseBackend;
import com.uxplima.uxmlib.storage.sql.Backend;

public enum TestBackend {
    SQLITE("sqlite", DatabaseBackend.SQLITE, Backend.SQLITE),
    MYSQL("mysql", DatabaseBackend.MARIADB, Backend.MYSQL),
    MARIADB("mariadb", DatabaseBackend.MARIADB, Backend.MARIADB),
    POSTGRESQL("postgresql", DatabaseBackend.POSTGRES, Backend.POSTGRESQL);

    public static final String PROPERTY = "uxm.backend";

    private final String id;
    private final DatabaseBackend runtime;
    private final Backend server;

    TestBackend(String id, DatabaseBackend runtime, Backend server) {
        this.id = id;
        this.runtime = runtime;
        this.server = server;
    }

    public static TestBackend selected() {
        String wanted = System.getProperty(PROPERTY, "sqlite").trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(backend -> backend.id.equals(wanted))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("uxm.backend names no backend: " + wanted));
    }

    public String id() {
        return id;
    }

    public DatabaseBackend runtime() {
        return runtime;
    }

    Backend server() {
        return server;
    }

    public boolean isFile() {
        return this == SQLITE;
    }
}
