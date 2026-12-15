package com.uxplima.uxmessentials.shared.application.port;

import java.util.Locale;
import java.util.Set;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public interface LocaleCatalog {

    String template(Locale locale, MessageKey key);

    Set<Locale> loadedLocales();

    boolean declares(String key);

    default Set<Locale> availableLocales() {
        return loadedLocales();
    }

    default boolean covers(Locale locale) {
        String language = locale.getLanguage();
        return !language.isEmpty()
                && availableLocales().stream()
                        .anyMatch(available -> available.getLanguage().equals(language));
    }

    default void reload() {}
}
