package com.uxplima.uxmessentials.shared.adapter.outbound.skin;

import java.net.URI;
import java.util.Optional;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public interface HttpFetcher {

    Optional<String> get(URI uri);

    default Optional<String> get(URI uri, @Nullable String authToken) {
        return get(uri);
    }

    default Optional<String> post(URI uri, String body) {
        return Optional.empty();
    }

    default HttpResponseView exchange(URI uri, String body, @Nullable String authToken) {
        return post(uri, body)
                .map(received -> HttpResponseView.of(200, received))
                .orElseGet(HttpResponseView::transportError);
    }

    default HttpResponseView exchangeGet(URI uri, @Nullable String authToken) {
        return get(uri, authToken)
                .map(received -> HttpResponseView.of(200, received))
                .orElseGet(HttpResponseView::transportError);
    }
}
