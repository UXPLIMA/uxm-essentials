package com.uxplima.uxmessentials.skin.domain;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record SkinPolicy(
        List<String> blockedSkins,
        List<String> restrictedSkins,
        List<String> allowedUrlHosts,
        List<String> defaultPool) {

    public SkinPolicy {
        blockedSkins = lowerCased(blockedSkins, "blockedSkins");
        restrictedSkins = lowerCased(restrictedSkins, "restrictedSkins");
        allowedUrlHosts = lowerCased(allowedUrlHosts, "allowedUrlHosts");
        defaultPool = List.copyOf(Objects.requireNonNull(defaultPool, "defaultPool"));
    }

    public boolean blocked(String skinName) {
        Objects.requireNonNull(skinName, "skinName");
        return blockedSkins.contains(skinName.toLowerCase(Locale.ROOT));
    }

    public boolean restricted(String skinName) {
        Objects.requireNonNull(skinName, "skinName");
        return restrictedSkins.contains(skinName.toLowerCase(Locale.ROOT));
    }

    public boolean urlAllowed(String url) {
        Objects.requireNonNull(url, "url");
        if (allowedUrlHosts.isEmpty()) {
            return true;
        }
        String host = hostOf(url);
        return host != null && allowedUrlHosts.contains(host);
    }

    public Optional<String> fallbackFor(UUID player) {
        Objects.requireNonNull(player, "player");
        if (defaultPool.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(defaultPool.get(Math.floorMod(player.hashCode(), defaultPool.size())));
    }

    private static @Nullable String hostOf(String url) {
        try {
            String host = URI.create(url).getHost();
            return host == null ? null : host.toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException malformed) {
            return null;
        }
    }

    private static List<String> lowerCased(List<String> values, String field) {
        Objects.requireNonNull(values, field);
        return values.stream().map(value -> value.toLowerCase(Locale.ROOT)).toList();
    }
}
