package com.uxplima.uxmessentials.persistence.runtime;

import java.util.Objects;
import java.util.function.Function;

import org.jooq.DSLContext;
import org.jooq.exception.DataAccessException;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class JooqRepository {

    private static final int DEADLOCK_ATTEMPTS = 3;

    private final DSLContext dsl;

    protected JooqRepository(DSLContext dsl) {
        this.dsl = Objects.requireNonNull(dsl, "dsl");
    }

    protected final DSLContext dsl() {
        return dsl;
    }

    protected final <T> T read(Function<DSLContext, T> query) {
        Objects.requireNonNull(query, "query");
        try {
            return query.apply(dsl);
        } catch (DataAccessException cause) {
            throw new PersistenceException("query failed", cause);
        }
    }

    protected final <T> T write(Function<DSLContext, T> work) {
        Objects.requireNonNull(work, "work");
        return Transactions.inTransaction(dsl, work);
    }

    protected final <T> T writeRetrying(Function<DSLContext, T> work) {
        Objects.requireNonNull(work, "work");
        return Transactions.inTransactionRetrying(dsl, DEADLOCK_ATTEMPTS, work);
    }
}
