package com.uxplima.uxmessentials.messaging.application;

import java.time.Clock;
import java.util.Collection;
import java.util.Objects;

import com.uxplima.uxmessentials.messaging.application.port.MailRepository;
import com.uxplima.uxmessentials.messaging.domain.MailItem;
import com.uxplima.uxmessentials.messaging.domain.MailSender;
import com.uxplima.uxmessentials.messaging.domain.MessageBody;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class SendMailToAll {

    private final MailRepository mail;
    private final Clock clock;

    public SendMailToAll(MailRepository mail, Clock clock) {
        this.mail = Objects.requireNonNull(mail, "mail");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public int sendToAll(PlayerRef sender, MessageBody body, Collection<PlayerRef> recipients) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(recipients, "recipients");
        MailSender from = MailSender.player(sender);
        int stored = 0;
        for (PlayerRef recipient : recipients) {
            Objects.requireNonNull(recipient, "recipient");
            mail.append(MailItem.compose(recipient, from, body, clock.instant()));
            stored++;
        }
        return stored;
    }
}
