package com.uxplima.uxmessentials.communication.domain;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.uxplima.uxmessentials.shared.display.BroadcastChannel;

public record AdvancementNoticeConfig(
        boolean enabled,
        boolean excludeRecipes,
        boolean onlyAnnounceable,
        Set<String> allow,
        Set<String> deny,
        String template,
        Map<String, String> perAdvancementTemplates,
        Set<BroadcastChannel> channels,
        Optional<String> sound) {

    public AdvancementNoticeConfig {
        allow = lowercased(Objects.requireNonNull(allow, "allow"));
        deny = lowercased(Objects.requireNonNull(deny, "deny"));
        Objects.requireNonNull(template, "template");
        perAdvancementTemplates =
                lowercasedKeys(Objects.requireNonNull(perAdvancementTemplates, "perAdvancementTemplates"));
        Objects.requireNonNull(sound, "sound");
        Set<BroadcastChannel> requested = Set.copyOf(Objects.requireNonNull(channels, "channels"));
        channels = requested.isEmpty() ? Set.of(BroadcastChannel.CHAT) : requested;
    }

    public static AdvancementNoticeConfig disabled() {
        return new AdvancementNoticeConfig(
                false, true, true, Set.of(), Set.of(), "", Map.of(), Set.of(BroadcastChannel.CHAT), Optional.empty());
    }

    private static Set<String> lowercased(Set<String> keys) {
        return keys.stream().map(key -> key.toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet());
    }

    private static Map<String, String> lowercasedKeys(Map<String, String> templates) {
        Map<String, String> normalized = new LinkedHashMap<>();
        templates.forEach((key, value) -> normalized.put(key.toLowerCase(Locale.ROOT), value));
        return Map.copyOf(normalized);
    }
}
