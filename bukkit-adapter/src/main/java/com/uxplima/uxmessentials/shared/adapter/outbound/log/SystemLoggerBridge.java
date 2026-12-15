package com.uxplima.uxmessentials.shared.adapter.outbound.log;

import java.text.MessageFormat;
import java.util.Objects;
import java.util.ResourceBundle;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class SystemLoggerBridge implements System.Logger {

    private final String name;
    private final Logger port;

    public SystemLoggerBridge(String name, Logger port) {
        this.name = Objects.requireNonNull(name, "name");
        this.port = Objects.requireNonNull(port, "port");
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public boolean isLoggable(Level level) {
        Objects.requireNonNull(level, "level");
        return true;
    }

    @Override
    public void log(
            Level level, @Nullable ResourceBundle bundle, @Nullable String message, @Nullable Throwable thrown) {
        Objects.requireNonNull(level, "level");
        write(level, message == null ? "" : message, thrown);
    }

    @Override
    public void log(Level level, @Nullable ResourceBundle bundle, @Nullable String format, @Nullable Object... params) {
        Objects.requireNonNull(level, "level");
        String text = format == null ? "" : format;
        write(level, params == null || params.length == 0 ? text : MessageFormat.format(text, params), null);
    }

    private void write(Level level, String line, @Nullable Throwable thrown) {
        switch (level) {
            case ERROR -> port.error(line, thrown == null ? new IllegalStateException(line) : thrown);
            case WARNING -> {
                if (thrown == null) {
                    port.warn(line);
                } else {
                    port.warn(line + ": {}", thrown);
                }
            }
            case INFO -> port.info(line);
            default -> port.debug(line);
        }
    }
}
