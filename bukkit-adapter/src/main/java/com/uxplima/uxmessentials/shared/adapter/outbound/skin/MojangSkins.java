package com.uxplima.uxmessentials.shared.adapter.outbound.skin;

import java.net.URI;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.port.SkinTextures;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MojangSkins implements SkinTextures {

    private static final String NAME_TO_UUID = "https://api.mojang.com/users/profiles/minecraft/";
    private static final String PROFILE = "https://sessionserver.mojang.com/session/minecraft/profile/";
    private static final String SIGNED_QUERY = "?unsigned=false";

    private static final long MAX_CACHED_NAMES = 512L;
    private static final Duration CACHE_TTL = Duration.ofHours(1L);

    private final Scheduler scheduler;
    private final Logger log;
    private final HttpFetcher fetcher;
    private final boolean enabled;
    private final Cache<String, Optional<SkinTexture>> cache;

    public MojangSkins(Scheduler scheduler, Logger log, HttpFetcher fetcher) {
        this(scheduler, log, fetcher, true);
    }

    public MojangSkins(Scheduler scheduler, Logger log, HttpFetcher fetcher, boolean enabled) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.fetcher = Objects.requireNonNull(fetcher, "fetcher");
        this.enabled = enabled;
        this.cache = Caffeine.newBuilder()
                .maximumSize(MAX_CACHED_NAMES)
                .expireAfterWrite(CACHE_TTL)
                .build();
    }

    @Override
    public CompletableFuture<Optional<SkinTexture>> byName(String username) {
        Objects.requireNonNull(username, "username");
        String key = key(username);
        Optional<SkinTexture> known = known(key);
        if (known != null) {
            return CompletableFuture.completedFuture(known);
        }
        CompletableFuture<Optional<SkinTexture>> result = new CompletableFuture<>();
        scheduler.async(() -> {
            try {
                result.complete(load(key));
            } catch (RuntimeException unexpected) {
                log.error("Unexpected failure resolving Mojang skin for username " + key, unexpected);
                result.complete(Optional.empty());
            }
        });
        return result;
    }

    @Override
    public Optional<SkinTexture> fetchNow(String username) {
        Objects.requireNonNull(username, "username");
        String key = key(username);
        Optional<SkinTexture> known = known(key);
        if (known != null) {
            return known;
        }
        try {
            return load(key);
        } catch (RuntimeException unexpected) {
            log.error("Unexpected failure resolving Mojang skin for username " + key, unexpected);
            return Optional.empty();
        }
    }

    @Override
    public void purge(String username) {
        Objects.requireNonNull(username, "username");
        cache.invalidate(key(username));
    }

    private static String key(String username) {
        return username.strip().toLowerCase(Locale.ROOT);
    }

    private Optional<SkinTexture> known(String key) {
        if (key.isEmpty() || !enabled) {
            return Optional.empty();
        }
        return cache.getIfPresent(key);
    }

    private Optional<SkinTexture> load(String key) {
        Optional<SkinTexture> skin = resolve(key);
        cache.put(key, skin);
        return skin;
    }

    private Optional<SkinTexture> resolve(String username) {
        Optional<URI> nameUri = uri(NAME_TO_UUID + username);
        if (nameUri.isEmpty()) {
            log.debug("Skin username {} is not a valid Mojang name lookup target", username);
            return Optional.empty();
        }
        Optional<String> profileBody = fetcher.get(nameUri.get());
        if (profileBody.isEmpty()) {
            log.debug("No Mojang profile resolved for skin username {}", username);
            return Optional.empty();
        }
        Optional<String> id = MojangProfileJson.uuid(profileBody.get());
        if (id.isEmpty()) {
            log.warn("Mojang name lookup for skin username {} returned no id", username);
            return Optional.empty();
        }
        Optional<URI> profileUri = uri(PROFILE + id.get() + SIGNED_QUERY);
        if (profileUri.isEmpty()) {
            log.warn("Mojang profile id {} for skin username {} is not a valid session target", id.get(), username);
            return Optional.empty();
        }
        Optional<String> textureBody = fetcher.get(profileUri.get());
        if (textureBody.isEmpty()) {
            log.warn("Mojang session profile for skin username {} ({}) returned no body", username, id.get());
            return Optional.empty();
        }
        Optional<SkinTexture> skin = MojangProfileJson.skin(textureBody.get());
        if (skin.isEmpty()) {
            log.warn("Mojang session profile for skin username {} carried no textures property", username);
        }
        return skin;
    }

    private static Optional<URI> uri(String spec) {
        try {
            return Optional.of(URI.create(spec));
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }
}
