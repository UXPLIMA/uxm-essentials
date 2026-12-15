package com.uxplima.uxmessentials.commandcontrol.domain;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class ChannelHidePolicy {

    private final boolean enabled;
    private final Set<String> allowedChannels;

    private ChannelHidePolicy(boolean enabled, Set<String> allowedChannels) {
        this.enabled = enabled;
        this.allowedChannels = allowedChannels;
    }

    public static ChannelHidePolicy of(boolean enabled, List<String> allowedChannels) {
        Objects.requireNonNull(allowedChannels, "allowedChannels");
        Set<String> allowed = new LinkedHashSet<>();
        for (String channel : allowedChannels) {
            if (channel != null && !channel.isBlank()) {
                allowed.add(normalize(channel));
            }
        }
        return new ChannelHidePolicy(enabled, Set.copyOf(allowed));
    }

    public List<String> filter(List<String> channels) {
        Objects.requireNonNull(channels, "channels");
        if (!enabled) {
            return List.copyOf(channels);
        }
        List<String> kept = new ArrayList<>(channels.size());
        for (String channel : channels) {
            if (channel != null && allowedChannels.contains(normalize(channel))) {
                kept.add(channel);
            }
        }
        return List.copyOf(kept);
    }

    public boolean allows(String channel) {
        Objects.requireNonNull(channel, "channel");
        return allowedChannels.contains(normalize(channel));
    }

    public boolean isEnabled() {
        return enabled;
    }

    private static String normalize(String channel) {
        return channel.trim().toLowerCase(Locale.ROOT);
    }
}
