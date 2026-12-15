package com.uxplima.uxmessentials.persistence.runtime;

import java.sql.SQLException;

import org.jooq.exception.DataAccessException;
import org.jooq.exception.SQLStateClass;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class IntegrityViolation {

    private static final String SQL_STATE_CLASS = "23";

    private IntegrityViolation() {}

    public static boolean causedBy(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof DataAccessException access
                    && access.sqlStateClass() == SQLStateClass.C23_INTEGRITY_CONSTRAINT_VIOLATION) {
                return true;
            }
            if (cause instanceof SQLException sql) {
                String state = sql.getSQLState();
                if (state != null && state.startsWith(SQL_STATE_CLASS)) {
                    return true;
                }
            }
        }
        return false;
    }
}
