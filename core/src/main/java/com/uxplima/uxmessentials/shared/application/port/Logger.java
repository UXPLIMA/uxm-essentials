package com.uxplima.uxmessentials.shared.application.port;

public interface Logger {

    void info(String message, Object... args);

    void warn(String message, Object... args);

    void error(String message, Throwable cause);

    void debug(String message, Object... args);
}
