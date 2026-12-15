package com.uxplima.uxmessentials.messaging.application;

import java.util.Objects;

import com.uxplima.uxmessentials.messaging.application.port.MailRepository;
import com.uxplima.uxmessentials.messaging.application.port.MessageDelivery;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class UnreadMailNotice {

    private final MailRepository mail;
    private final MessageDelivery delivery;
    private final Logger log;
    private final NetworkPresence presence;

    public UnreadMailNotice(MailRepository mail, MessageDelivery delivery, Logger log, NetworkPresence presence) {
        this.mail = Objects.requireNonNull(mail, "mail");
        this.delivery = Objects.requireNonNull(delivery, "delivery");
        this.log = Objects.requireNonNull(log, "log");
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    public boolean moving(PlayerRef player) {
        return presence.cameFrom(Objects.requireNonNull(player, "player").uuid(), NetworkPresence.SWITCH_WINDOW)
                .isPresent();
    }

    public void joined(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        long unread;
        try {
            unread = mail.unreadCount(player);
        } catch (RuntimeException unreachable) {
            log.warn(
                    "event=mail_unread_count_failed player={} reason={}",
                    player.name(),
                    String.valueOf(unreachable.getMessage()));
            return;
        }
        if (unread > 0) {
            delivery.notifyUnreadMail(player, unread);
        }
    }
}
