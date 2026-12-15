package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import com.uxplima.uxmessentials.shared.application.placeholder.PlaceholderSpec;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class PlaceholderRoute {

    static final String LEGACY_IDENTIFIER = "uxmessentials";

    static final int WARNED_KEYS = 256;

    private final Logger log;
    private final Set<String> warned = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean overflowed = new AtomicBoolean();

    private PlaceholderRoute(Logger log) {
        this.log = log;
    }

    static String sharedPrefix() {
        String prefix = PlaceholderSpec.PREFIX;
        return prefix.substring(prefix.indexOf('_') + 1, prefix.length() - 1);
    }

    static PlaceholderRoute legacy(Logger log) {
        return new PlaceholderRoute(Objects.requireNonNull(log, "log"));
    }

    String identifier() {
        return LEGACY_IDENTIFIER;
    }

    Optional<String> key(String params) {
        Objects.requireNonNull(params, "params");
        if (params.isEmpty()) {
            return Optional.empty();
        }
        warnOnce(params);
        return Optional.of(params);
    }

    private void warnOnce(String key) {
        String folded = key.toLowerCase(Locale.ROOT);
        if (warned.contains(folded)) {
            return;
        }
        if (warned.size() >= WARNED_KEYS) {
            if (overflowed.compareAndSet(false, true)) {
                log.warn(
                        "event=papi_placeholder_deprecated_more named={} note=more %{}_...% placeholders are in use;"
                                + " search every plugin folder for {}_",
                        WARNED_KEYS, LEGACY_IDENTIFIER, LEGACY_IDENTIFIER);
            }
            return;
        }
        if (warned.add(folded)) {
            log.warn(
                    "event=papi_placeholder_deprecated read=%{}_{}% use=%{}{}% note=the old form stops answering in"
                            + " a later release, so edit every file that still holds it",
                    LEGACY_IDENTIFIER, key, PlaceholderSpec.PREFIX, key);
        }
    }
}
