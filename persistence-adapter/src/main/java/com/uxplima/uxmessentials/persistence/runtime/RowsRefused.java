package com.uxplima.uxmessentials.persistence.runtime;

import java.sql.SQLException;

import org.jooq.exception.DataAccessException;
import org.jooq.exception.SQLStateClass;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RowsRefused {

    private static final String DATA_EXCEPTION = "22";

    private RowsRefused() {}

    public static boolean causedBy(Throwable failure) {
        if (IntegrityViolation.causedBy(failure)) {
            return true;
        }
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof DataAccessException access
                    && access.sqlStateClass() == SQLStateClass.C22_DATA_EXCEPTION) {
                return true;
            }
            if (cause instanceof SQLException sql) {
                String state = sql.getSQLState();
                if (state != null && state.startsWith(DATA_EXCEPTION)) {
                    return true;
                }
            }
        }
        return false;
    }
}
