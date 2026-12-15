package com.uxplima.uxmessentials.rest.auth;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;

public record ApiToken(String label, String hash, Set<String> scopes, Instant createdAt) {

    public ApiToken {
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(hash, "hash");
        scopes = Set.copyOf(Objects.requireNonNull(scopes, "scopes"));
        Objects.requireNonNull(createdAt, "createdAt");
        if (label.isBlank()) {
            throw new IllegalArgumentException("a token label must not be blank");
        }
    }

    public boolean allows(String scope) {
        return scopes.contains(scope);
    }
}
