package com.uxplima.uxmessentials.rest.http;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record HttpRequest(
        String method, String path, Map<String, String> query, Map<String, String> headers, String body) {

    public HttpRequest {
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(path, "path");
        query = Map.copyOf(Objects.requireNonNull(query, "query"));
        headers = Map.copyOf(Objects.requireNonNull(headers, "headers"));
        Objects.requireNonNull(body, "body");
    }

    public Optional<String> header(String name) {
        return Optional.ofNullable(headers.get(name.toLowerCase(java.util.Locale.ROOT)));
    }

    public Optional<String> queryParam(String name) {
        return Optional.ofNullable(query.get(name));
    }

    public boolean isWebSocketUpgrade() {
        return header("upgrade")
                .map(value -> value.equalsIgnoreCase("websocket"))
                .orElse(false);
    }
}
