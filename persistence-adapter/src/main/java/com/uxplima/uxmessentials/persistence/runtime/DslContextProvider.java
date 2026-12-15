package com.uxplima.uxmessentials.persistence.runtime;

import java.util.Objects;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.conf.MappedSchema;
import org.jooq.conf.MappedTable;
import org.jooq.conf.RenderMapping;
import org.jooq.conf.Settings;
import org.jooq.impl.DSL;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DslContextProvider {

    private DslContextProvider() {}

    public static DSLContext create(DataSource dataSource, SQLDialect dialect, String tablePrefix) {
        Objects.requireNonNull(dataSource, "dataSource");
        Objects.requireNonNull(dialect, "dialect");
        Objects.requireNonNull(tablePrefix, "tablePrefix");
        silenceJooqBanner();
        if (tablePrefix.isEmpty()) {
            return DSL.using(dataSource, dialect);
        }
        Settings settings = new Settings()
                .withRenderMapping(new RenderMapping()
                        .withSchemata(new MappedSchema()
                                .withInput("")
                                .withTables(new MappedTable()
                                        .withInputExpression(Pattern.compile("(.+)"))
                                        .withOutput(tablePrefix + "$1"))));
        return DSL.using(dataSource, dialect, settings);
    }

    private static void silenceJooqBanner() {
        if (System.getProperty("org.jooq.no-logo") == null) {
            System.setProperty("org.jooq.no-logo", "true");
        }
        if (System.getProperty("org.jooq.no-tips") == null) {
            System.setProperty("org.jooq.no-tips", "true");
        }
    }
}
