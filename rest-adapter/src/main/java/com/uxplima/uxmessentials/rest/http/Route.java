package com.uxplima.uxmessentials.rest.http;

import java.util.Locale;
import java.util.Objects;

public record Route(String method, PathPattern path, String scope, RestHandler handler) {

    public Route {
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(handler, "handler");
        method = method.toUpperCase(Locale.ROOT);
    }

    public static Route of(String method, String path, String scope, RestHandler handler) {
        return new Route(method, PathPattern.of(path), scope, handler);
    }

    public String describe() {
        return method + " " + path.source() + " [" + scope + "]";
    }
}
