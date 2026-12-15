package com.uxplima.uxmessentials.vote.application;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.uxplima.uxmessentials.shared.display.BroadcastChannel;
import com.uxplima.uxmessentials.vote.domain.BroadcastType;

public record BroadcastSettings(
        BroadcastType type, Duration cooldown, Set<BroadcastChannel> channels, Set<String> blacklist) {

    public BroadcastSettings {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(cooldown, "cooldown");
        Objects.requireNonNull(channels, "channels");
        Objects.requireNonNull(blacklist, "blacklist");
        channels = Set.copyOf(channels);
        blacklist =
                blacklist.stream().map(name -> name.toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet());
    }
}
