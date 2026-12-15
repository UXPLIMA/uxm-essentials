package com.uxplima.uxmessentials.playerwarps.adapter.outbound;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.messaging.application.port.MailRepository;
import com.uxplima.uxmessentials.messaging.domain.MailItem;
import com.uxplima.uxmessentials.messaging.domain.MailSender;
import com.uxplima.uxmessentials.messaging.domain.MessageBody;
import com.uxplima.uxmessentials.playerwarps.application.port.RentMailer;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MailRentMailer implements RentMailer {

    private final MailRepository mail;
    private final Messages messages;
    private final Clock clock;
    private final Logger log;

    public MailRentMailer(MailRepository mail, Messages messages, Clock clock, Logger log) {
        this.mail = Objects.requireNonNull(mail, "mail");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public void mail(PlayerRef owner, MessageKey key, Map<String, String> placeholders) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(placeholders, "placeholders");
        try {
            String rendered = messages.resolve(owner, key, placeholders).strip();
            if (rendered.isEmpty()) {
                return;
            }
            String senderName = messages.resolve(owner, PlayerwarpsMessageKey.PWARP_RENT_MAIL_SENDER, Map.of());
            MailItem item = MailItem.compose(
                    owner, MailSender.system(senderName), MessageBody.of(clamp(rendered)), clock.instant());
            mail.append(item);
        } catch (RuntimeException failure) {
            log.warn("event=playerwarp_rent_reminder_failed owner={} reason={}", owner.uuid(), failure.toString());
        }
    }

    private static String clamp(String body) {
        return body.length() <= MessageBody.MAX_LENGTH ? body : body.substring(0, MessageBody.MAX_LENGTH);
    }
}
