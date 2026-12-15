package com.uxplima.uxmessentials.discord;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

public final class AuditNoticeSubscriber {

    private final NotificationSource source;
    private final NotificationForwarder forwarder;
    private final NotificationRateLimiter rateLimiter;
    private final AtomicReference<NotificationSource.Subscription> subscription = new AtomicReference<>();

    public AuditNoticeSubscriber(
            NotificationSource source, NotificationForwarder forwarder, NotificationRateLimiter rateLimiter) {
        this.source = Objects.requireNonNull(source, "source");
        this.forwarder = Objects.requireNonNull(forwarder, "forwarder");
        this.rateLimiter = Objects.requireNonNull(rateLimiter, "rateLimiter");
    }

    public void start() {
        subscription.updateAndGet(existing -> existing != null ? existing : source.subscribe(this::handle));
    }

    public void stop() {
        NotificationSource.Subscription open = subscription.getAndSet(null);
        if (open != null) {
            open.close();
        }
    }

    boolean handle(AuditNotice notice) {
        Objects.requireNonNull(notice, "notice");
        Optional<Notification> formatted = NotificationFormatter.format(notice);
        if (formatted.isEmpty() || !rateLimiter.tryAcquire()) {
            return false;
        }
        return forwarder.forward(formatted.get());
    }
}
