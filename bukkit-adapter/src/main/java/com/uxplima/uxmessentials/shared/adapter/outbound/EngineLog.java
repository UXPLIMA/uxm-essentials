package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.common.Log;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EngineLog {

    private EngineLog() {}

    public static Log of(Logger logger) {
        Objects.requireNonNull(logger, "logger");
        return new Log() {

            @Override
            public void info(String message, Object... args) {
                logger.info(message, args);
            }

            @Override
            public void warn(String message, Object... args) {
                logger.warn(message, args);
            }

            @Override
            public void error(String message, Throwable cause) {
                logger.error(message, cause);
            }

            @Override
            public void debug(String message, Object... args) {
                logger.debug(message, args);
            }
        };
    }
}
