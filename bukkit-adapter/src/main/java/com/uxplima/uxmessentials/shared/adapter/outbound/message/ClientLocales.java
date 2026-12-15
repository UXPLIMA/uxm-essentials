package com.uxplima.uxmessentials.shared.adapter.outbound.message;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ClientLocales {

    private final ConcurrentHashMap<UUID, Locale> known = new ConcurrentHashMap<>();

    public void remember(UUID player, Locale locale) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(locale, "locale");
        known.compute(player, (id, before) -> locale);
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        known.compute(player, (id, before) -> null);
    }

    public Optional<Locale> of(UUID player) {
        Objects.requireNonNull(player, "player");
        return Optional.ofNullable(known.get(player));
    }
}
