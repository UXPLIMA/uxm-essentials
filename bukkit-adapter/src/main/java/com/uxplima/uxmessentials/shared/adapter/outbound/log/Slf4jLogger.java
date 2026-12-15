package com.uxplima.uxmessentials.shared.adapter.outbound.log;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class Slf4jLogger implements Logger {

    private final org.slf4j.Logger delegate;

    public Slf4jLogger(org.slf4j.Logger delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    public void info(String message, Object... args) {
        delegate.info(TrustedMarkup.strip(message), unmarked(args));
    }

    @Override
    public void warn(String message, Object... args) {
        delegate.warn(TrustedMarkup.strip(message), unmarked(args));
    }

    @Override
    public void error(String message, Throwable cause) {
        delegate.error(TrustedMarkup.strip(message), cause);
    }

    @Override
    public void debug(String message, Object... args) {
        delegate.debug(TrustedMarkup.strip(message), unmarked(args));
    }

    private static Object[] unmarked(Object... args) {
        Object[] out = args.clone();
        for (int i = 0; i < out.length; i++) {
            if (out[i] instanceof String text) {
                out[i] = TrustedMarkup.strip(text);
            }
        }
        return out;
    }
}
