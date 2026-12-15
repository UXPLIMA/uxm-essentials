package com.uxplima.uxmessentials.discord;

import java.util.Objects;
import java.util.Optional;

public final class NotificationForwarder {

    private final DiscordGateway gateway;
    private final DiscordConfig config;

    public NotificationForwarder(DiscordGateway gateway, DiscordConfig config) {
        this.gateway = Objects.requireNonNull(gateway, "gateway");
        this.config = Objects.requireNonNull(config, "config");
    }

    public boolean forward(Notification notification) {
        Objects.requireNonNull(notification, "notification");
        if (!gateway.isConnected() || belowEcoThreshold(notification)) {
            return false;
        }
        Optional<String> channelId = config.channelFor(notification.category());
        if (channelId.isEmpty()) {
            return false;
        }
        gateway.sendToChannel(channelId.get(), notification.message());
        return true;
    }

    private boolean belowEcoThreshold(Notification notification) {
        if (notification.category() != EventCategory.ECONOMY) {
            return false;
        }
        return notification
                .amount()
                .map(amount -> amount < config.minEcoNotify())
                .orElse(false);
    }
}
