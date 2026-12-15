package com.uxplima.uxmessentials.messaging.application.port;

import java.time.Instant;

import com.uxplima.uxmessentials.messaging.domain.MailBox;
import com.uxplima.uxmessentials.messaging.domain.MailItem;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface MailRepository {

    MailBox load(PlayerRef recipient);

    long unreadCount(PlayerRef recipient);

    MailItem append(MailItem item);

    void markAllRead(PlayerRef recipient);

    void clear(PlayerRef recipient);

    int deleteSentBefore(Instant cutoff);
}
