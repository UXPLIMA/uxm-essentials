package com.uxplima.uxmessentials.api.audit;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record AuditEntry(String event, Map<String, String> fields) {

    public AuditEntry {
        Objects.requireNonNull(event, "event");
        fields = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(fields, "fields")));
    }

    public Optional<String> field(String key) {
        return Optional.ofNullable(fields.get(key));
    }
}
