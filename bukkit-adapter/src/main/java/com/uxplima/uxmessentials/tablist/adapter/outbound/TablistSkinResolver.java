package com.uxplima.uxmessentials.tablist.adapter.outbound;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.tablist.domain.TablistSkinSource;
import com.uxplima.uxmessentials.tablist.domain.TablistSkinSource.PlayerName;
import com.uxplima.uxmessentials.tablist.domain.TablistSkinSource.Texture;
import com.uxplima.uxmlib.packet.tablist.TabSkin;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TablistSkinResolver {

    private static final long MAX_CACHED_NAMES = 256L;
    private static final Duration CACHE_TTL = Duration.ofMinutes(30L);

    private final MojangProfileSource profiles;
    private final Scheduler scheduler;
    private final Cache<String, Optional<TabSkin>> offlineCache;
    private final Cache<String, Boolean> inFlight;

    public TablistSkinResolver(MojangProfileSource profiles, Scheduler scheduler) {
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.offlineCache = Caffeine.newBuilder()
                .maximumSize(MAX_CACHED_NAMES)
                .expireAfterWrite(CACHE_TTL)
                .build();
        this.inFlight = Caffeine.newBuilder()
                .maximumSize(MAX_CACHED_NAMES)
                .expireAfterWrite(CACHE_TTL)
                .build();
    }

    public Optional<TabSkin> resolve(TablistSkinSource source) {
        Objects.requireNonNull(source, "source");
        return switch (source) {
            case Texture texture ->
                Optional.of(new TabSkin(texture.value(), texture.signature().orElse(null)));
            case PlayerName playerName -> resolvePlayer(playerName.name());
        };
    }

    private Optional<TabSkin> resolvePlayer(String name) {
        Optional<TabSkin> online = profiles.onlineTexture(name);
        if (online.isPresent()) {
            return online;
        }
        return offlineSkin(name);
    }

    private Optional<TabSkin> offlineSkin(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        Optional<TabSkin> cached = offlineCache.getIfPresent(key);
        if (cached != null) {
            return cached;
        }
        scheduleFetch(name, key);
        return Optional.empty();
    }

    private void scheduleFetch(String name, String key) {
        if (inFlight.getIfPresent(key) != null) {
            return;
        }
        inFlight.put(key, Boolean.TRUE);
        scheduler.async(() -> {
            try {
                offlineCache.put(key, profiles.fetchTexture(name));
            } finally {
                inFlight.invalidate(key);
            }
        });
    }
}
