package com.uxplima.uxmessentials.shared.application.message;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class LocaleScope {

    private static final ThreadLocal<Binding> CURRENT = new ThreadLocal<>();

    private LocaleScope() {}

    public static void runWith(UUID requester, Locale locale, Runnable body) {
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(body, "body");
        Binding previous = CURRENT.get();
        CURRENT.set(new Binding(requester, locale));
        try {
            body.run();
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }

    public static Locale forViewer(UUID viewer, Locale fallback) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(fallback, "fallback");
        Binding current = CURRENT.get();
        return current != null && current.requester().equals(viewer) ? current.locale() : fallback;
    }

    private record Binding(UUID requester, Locale locale) {}
}
