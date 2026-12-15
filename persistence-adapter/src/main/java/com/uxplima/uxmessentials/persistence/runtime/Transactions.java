package com.uxplima.uxmessentials.persistence.runtime;

import java.util.Objects;
import java.util.function.Function;

import org.jooq.DSLContext;
import org.jooq.exception.DataAccessException;
import org.jooq.exception.SQLStateClass;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class Transactions {

    private Transactions() {}

    public static <T> T inTransaction(DSLContext dsl, Function<DSLContext, T> work) {
        Objects.requireNonNull(dsl, "dsl");
        Objects.requireNonNull(work, "work");
        try {
            return dsl.transactionResult(configuration -> work.apply(configuration.dsl()));
        } catch (DataAccessException cause) {
            throw new PersistenceException("transaction failed and was rolled back", cause);
        }
    }

    public static <T> T inTransactionRetrying(DSLContext dsl, int attempts, Function<DSLContext, T> work) {
        Objects.requireNonNull(dsl, "dsl");
        Objects.requireNonNull(work, "work");
        if (attempts < 1) {
            throw new IllegalArgumentException("attempts must be at least 1: " + attempts);
        }
        for (int attempt = 1; ; attempt++) {
            try {
                return dsl.transactionResult(configuration -> work.apply(configuration.dsl()));
            } catch (DataAccessException cause) {
                if (attempt >= attempts || cause.sqlStateClass() != SQLStateClass.C40_TRANSACTION_ROLLBACK) {
                    throw new PersistenceException("transaction failed and was rolled back", cause);
                }
            }
        }
    }
}
