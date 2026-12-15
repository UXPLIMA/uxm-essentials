package com.uxplima.uxmessentials.shared.adapter.outbound.skin;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class MineSkinService {

    public static final String GENERATE_V2_ENDPOINT = "https://api.mineskin.org/v2/generate";

    public static final String QUEUE_V2_ENDPOINT = "https://api.mineskin.org/v2/queue/";

    public static final String VISIBILITY = "unlisted";

    public static final int MAX_POLL_ATTEMPTS = 6;

    public static final int MAX_RATE_LIMIT_RETRIES = 2;

    public static final Duration GENERATE_TIMEOUT = Duration.ofSeconds(12L);

    public static final Duration DEFAULT_POLL_DELAY = Duration.ofMillis(800L);

    private static final long MAX_CACHED_URLS = 256L;
    private static final Duration POSITIVE_TTL = Duration.ofHours(12L);
    private static final Duration NEGATIVE_TTL = Duration.ofMinutes(5L);

    private final Scheduler scheduler;
    private final Logger log;
    private final MineSkinV2 v2;
    private final Cache<String, Optional<SignedSkin>> positive;
    private final Cache<String, Optional<SignedSkin>> negative;

    public MineSkinService(Scheduler scheduler, Logger log, HttpFetcher fetcher, @Nullable String apiKey) {
        this(scheduler, log, fetcher, apiKey, DEFAULT_POLL_DELAY);
    }

    public MineSkinService(
            Scheduler scheduler, Logger log, HttpFetcher fetcher, @Nullable String apiKey, Duration pollDelay) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        Objects.requireNonNull(fetcher, "fetcher");
        Objects.requireNonNull(pollDelay, "pollDelay");
        this.v2 = new MineSkinV2(
                fetcher,
                log,
                URI.create(GENERATE_V2_ENDPOINT),
                QUEUE_V2_ENDPOINT,
                (apiKey == null || apiKey.isBlank()) ? null : apiKey,
                VISIBILITY,
                MAX_POLL_ATTEMPTS,
                MAX_RATE_LIMIT_RETRIES,
                pollDelay,
                MineSkinV2.Sleeper::blocking);
        this.positive = Caffeine.newBuilder()
                .maximumSize(MAX_CACHED_URLS)
                .expireAfterWrite(POSITIVE_TTL)
                .build();
        this.negative = Caffeine.newBuilder()
                .maximumSize(MAX_CACHED_URLS)
                .expireAfterWrite(NEGATIVE_TTL)
                .build();
    }

    public CompletableFuture<Optional<SignedSkin>> fetchFromUrl(String imageUrl) {
        Objects.requireNonNull(imageUrl, "imageUrl");
        String key = imageUrl.strip();
        if (key.isEmpty() || !isUsableImageUrl(key)) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        Optional<SignedSkin> hit = positive.getIfPresent(key);
        if (hit != null) {
            return CompletableFuture.completedFuture(hit);
        }
        Optional<SignedSkin> miss = negative.getIfPresent(key);
        if (miss != null) {
            return CompletableFuture.completedFuture(miss);
        }
        CompletableFuture<Optional<SignedSkin>> result = new CompletableFuture<>();
        scheduler.async(() -> {
            try {
                result.complete(load(key, null));
            } catch (RuntimeException unexpected) {
                log.error("Unexpected failure generating MineSkin skin for image URL " + key, unexpected);
                result.complete(Optional.empty());
            }
        });
        return result;
    }

    private Optional<SignedSkin> load(String imageUrl, @Nullable String variant) {
        Optional<SignedSkin> skin = v2.generate(imageUrl, variant);
        String key = cacheKey(imageUrl, variant);
        if (skin.isPresent()) {
            positive.put(key, skin);
        } else {
            negative.put(key, skin);
        }
        return skin;
    }

    public Optional<SignedSkin> generateNow(String imageUrl, @Nullable String variant) {
        Objects.requireNonNull(imageUrl, "imageUrl");
        String key = imageUrl.strip();
        if (key.isEmpty() || !(isUsableImageUrl(key) || isDataUrl(key))) {
            return Optional.empty();
        }
        String cacheKey = cacheKey(key, variant);
        Optional<SignedSkin> hit = positive.getIfPresent(cacheKey);
        if (hit != null) {
            return hit;
        }
        Optional<SignedSkin> miss = negative.getIfPresent(cacheKey);
        if (miss != null) {
            return miss;
        }
        try {
            return load(key, variant);
        } catch (RuntimeException unexpected) {
            log.error("Unexpected failure generating MineSkin skin for image URL " + summarise(key), unexpected);
            return Optional.empty();
        }
    }

    private static String cacheKey(String imageUrl, @Nullable String variant) {
        return variant == null || variant.isBlank() ? imageUrl : variant + ":" + imageUrl;
    }

    private static boolean isDataUrl(String spec) {
        return spec.startsWith("data:image/");
    }

    private static String summarise(String imageUrl) {
        return imageUrl.length() <= 96 ? imageUrl : imageUrl.substring(0, 96) + "...";
    }

    private static boolean isUsableImageUrl(String spec) {
        URI uri;
        try {
            uri = URI.create(spec);
        } catch (IllegalArgumentException malformed) {
            return false;
        }
        String scheme = uri.getScheme();
        return uri.getHost() != null
                && scheme != null
                && (scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"));
    }
}
