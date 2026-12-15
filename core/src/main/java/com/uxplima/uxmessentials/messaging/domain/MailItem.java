package com.uxplima.uxmessentials.messaging.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record MailItem(
        MailId id, PlayerRef recipient, MailSender sender, MessageBody body, Instant sentAt, boolean read) {

    public MailItem {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(sentAt, "sentAt");
    }

    public static MailItem compose(PlayerRef recipient, MailSender sender, MessageBody body, Instant sentAt) {
        return new MailItem(MailId.UNASSIGNED, recipient, sender, body, sentAt, false);
    }

    public MailItem withId(MailId assigned) {
        return new MailItem(Objects.requireNonNull(assigned, "assigned"), recipient, sender, body, sentAt, read);
    }

    public MailItem markRead() {
        return read ? this : new MailItem(id, recipient, sender, body, sentAt, true);
    }

    public boolean isExpired(Instant now, Duration retention) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(retention, "retention");
        if (retention.isZero() || retention.isNegative()) {
            return false;
        }
        return sentAt.plus(retention).isBefore(now);
    }
}
