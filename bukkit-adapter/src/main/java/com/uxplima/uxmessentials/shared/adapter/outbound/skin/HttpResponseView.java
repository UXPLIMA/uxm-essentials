package com.uxplima.uxmessentials.shared.adapter.outbound.skin;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record HttpResponseView(int status, Optional<String> body, OptionalLong retryAfterSeconds) {

    public HttpResponseView {
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(retryAfterSeconds, "retryAfterSeconds");
    }

    public static HttpResponseView transportError() {
        return new HttpResponseView(0, Optional.empty(), OptionalLong.empty());
    }

    public static HttpResponseView of(int status, String body) {
        return new HttpResponseView(status, Optional.of(Objects.requireNonNull(body, "body")), OptionalLong.empty());
    }
}
