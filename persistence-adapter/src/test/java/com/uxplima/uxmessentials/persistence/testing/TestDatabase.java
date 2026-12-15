package com.uxplima.uxmessentials.persistence.testing;

import java.util.Objects;

import javax.sql.DataSource;

import com.uxplima.uxmessentials.persistence.runtime.DatabaseBackend;
import org.jooq.DSLContext;

public record TestDatabase(TestBackend backend, DataSource dataSource, DSLContext dsl) {

    public TestDatabase {
        Objects.requireNonNull(backend, "backend");
        Objects.requireNonNull(dataSource, "dataSource");
        Objects.requireNonNull(dsl, "dsl");
    }

    public DatabaseBackend runtime() {
        return backend.runtime();
    }
}
