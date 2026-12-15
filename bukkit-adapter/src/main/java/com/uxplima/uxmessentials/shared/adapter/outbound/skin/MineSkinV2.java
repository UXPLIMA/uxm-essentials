package com.uxplima.uxmessentials.shared.adapter.outbound.skin;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class MineSkinV2 {

    private static final Gson GSON = new Gson();
    private static final int HTTP_TOO_MANY_REQUESTS = 429;
    private static final Duration MAX_RETRY_AFTER = Duration.ofSeconds(5L);

    private final HttpFetcher fetcher;
    private final Logger log;
    private final URI generateEndpoint;
    private final String queueEndpointBase;
    private final @Nullable String apiKey;
    private final String visibility;
    private final int maxPollAttempts;
    private final int maxRateLimitRetries;
    private final Duration delay;
    private final Sleeper sleeper;

    MineSkinV2(
            HttpFetcher fetcher,
            Logger log,
            URI generateEndpoint,
            String queueEndpointBase,
            @Nullable String apiKey,
            String visibility,
            int maxPollAttempts,
            int maxRateLimitRetries,
            Duration delay,
            Sleeper sleeper) {
        this.fetcher = Objects.requireNonNull(fetcher, "fetcher");
        this.log = Objects.requireNonNull(log, "log");
        this.generateEndpoint = Objects.requireNonNull(generateEndpoint, "generateEndpoint");
        this.queueEndpointBase = Objects.requireNonNull(queueEndpointBase, "queueEndpointBase");
        this.apiKey = apiKey;
        this.visibility = Objects.requireNonNull(visibility, "visibility");
        this.maxPollAttempts = maxPollAttempts;
        this.maxRateLimitRetries = maxRateLimitRetries;
        this.delay = Objects.requireNonNull(delay, "delay");
        this.sleeper = Objects.requireNonNull(sleeper, "sleeper");
    }

    Optional<SignedSkin> generate(String imageUrl) {
        return generate(imageUrl, null);
    }

    Optional<SignedSkin> generate(String imageUrl, @Nullable String variant) {
        for (int attempt = 0; attempt <= maxRateLimitRetries; attempt++) {
            HttpResponseView response = fetcher.exchange(generateEndpoint, requestBody(imageUrl, variant), apiKey);
            if (response.status() == HTTP_TOO_MANY_REQUESTS) {
                if (attempt == maxRateLimitRetries || !backoff(response, imageUrl)) {
                    return Optional.empty();
                }
                continue;
            }
            return fromGenerateResponse(response, imageUrl);
        }
        return Optional.empty();
    }

    private Optional<SignedSkin> fromGenerateResponse(HttpResponseView response, String imageUrl) {
        Optional<String> body = response.body();
        if (body.isEmpty()) {
            log.debug(
                    "MineSkin v2 generate for image URL {} returned no body (status {})", imageUrl, response.status());
            return Optional.empty();
        }
        Optional<SignedSkin> inline = MineSkinJson.skin(body.get());
        if (inline.isPresent()) {
            return inline;
        }
        Optional<String> jobId = MineSkinJson.jobId(body.get());
        if (jobId.isPresent()) {
            return poll(jobId.get(), imageUrl);
        }
        log.warn("MineSkin v2 generate response for image URL {} carried neither texture nor job id", imageUrl);
        return Optional.empty();
    }

    private Optional<SignedSkin> poll(String jobId, String imageUrl) {
        Optional<URI> endpoint = queueUri(jobId);
        if (endpoint.isEmpty()) {
            return Optional.empty();
        }
        for (int attempt = 0; attempt < maxPollAttempts; attempt++) {
            if (!sleep()) {
                return Optional.empty();
            }
            HttpResponseView response = fetcher.exchangeGet(endpoint.get(), apiKey);
            Optional<SignedSkin> ready = response.body().flatMap(MineSkinJson::skin);
            if (ready.isPresent()) {
                return ready;
            }
        }
        log.debug("MineSkin v2 job {} for image URL {} not ready after {} polls", jobId, imageUrl, maxPollAttempts);
        return Optional.empty();
    }

    private boolean backoff(HttpResponseView response, String imageUrl) {
        OptionalLong retryAfter = response.retryAfterSeconds();
        Duration wait = retryAfter.isPresent() ? cap(Duration.ofSeconds(retryAfter.getAsLong())) : delay;
        log.debug("MineSkin v2 rate-limited for image URL {}; backing off {}", imageUrl, wait);
        return sleepFor(wait);
    }

    private static Duration cap(Duration requested) {
        Duration nonNegative = requested.isNegative() ? Duration.ZERO : requested;
        return nonNegative.compareTo(MAX_RETRY_AFTER) > 0 ? MAX_RETRY_AFTER : nonNegative;
    }

    private boolean sleep() {
        return sleepFor(delay);
    }

    private boolean sleepFor(Duration wait) {
        if (wait.isZero() || wait.isNegative()) {
            return true;
        }
        return sleeper.sleep(wait.toMillis());
    }

    private Optional<URI> queueUri(String jobId) {
        try {
            return Optional.of(URI.create(queueEndpointBase + jobId));
        } catch (IllegalArgumentException malformed) {
            log.warn("MineSkin v2 queue endpoint for job {} is not a valid URI", jobId);
            return Optional.empty();
        }
    }

    private String requestBody(String imageUrl, @Nullable String variant) {
        JsonObject body = new JsonObject();
        body.addProperty("url", imageUrl);
        body.addProperty("visibility", visibility);
        if (variant != null && !variant.isBlank()) {
            body.addProperty("variant", variant);
        }
        return GSON.toJson(body);
    }

    @FunctionalInterface
    interface Sleeper {

        boolean sleep(long millis);

        static boolean blocking(long millis) {
            try {
                Thread.sleep(millis);
                return true;
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
    }
}
