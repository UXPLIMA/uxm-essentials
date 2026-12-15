package com.uxplima.uxmessentials.messaging.adapter;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MessagingSettings {

    private static final long DEFAULT_REPLY_TTL_SECONDS = 300L;
    private static final long DEFAULT_MAIL_RETENTION_DAYS = 30L;
    private static final long DEFAULT_SWEEP_MINUTES = 30L;
    private static final boolean DEFAULT_OFFLINE_TO_MAIL = true;

    private final Duration replyTtl;
    private final Duration mailRetention;
    private final Duration sweepInterval;
    private final boolean offlineToMail;

    public MessagingSettings(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        this.replyTtl = Duration.ofSeconds(config.getLong("reply-ttl-seconds", DEFAULT_REPLY_TTL_SECONDS));
        this.mailRetention = Duration.ofDays(config.getLong("mail-retention-days", DEFAULT_MAIL_RETENTION_DAYS));
        this.sweepInterval = Duration.ofMinutes(config.getLong("mail-sweep-minutes", DEFAULT_SWEEP_MINUTES));
        this.offlineToMail = config.getBoolean("offline-to-mail", DEFAULT_OFFLINE_TO_MAIL);
    }

    public Duration replyTtl() {
        return replyTtl;
    }

    public Duration mailRetention() {
        return mailRetention;
    }

    public Duration sweepInterval() {
        return sweepInterval;
    }

    public boolean offlineToMail() {
        return offlineToMail;
    }
}
