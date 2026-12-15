package com.uxplima.uxmessentials.discord;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record AuditNotice(
        EventCategory category,
        String event,
        String actor,
        Optional<String> target,
        Map<String, String> fields,
        Optional<Long> amount,
        String originServer) {

    public static final String DISCORD_ORIGIN = "discord";

    public AuditNotice {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(event, "event");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        fields = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(fields, "fields")));
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(originServer, "originServer");
    }

    public boolean fromBridge() {
        return originServer.equalsIgnoreCase(DISCORD_ORIGIN);
    }
}
