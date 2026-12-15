package com.uxplima.uxmessentials.persistence.runtime;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PersistenceException extends RuntimeException {

    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }

    public PersistenceException(String message) {
        super(message);
    }
}
