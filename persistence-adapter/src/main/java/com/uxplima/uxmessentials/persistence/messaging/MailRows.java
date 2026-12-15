package com.uxplima.uxmessentials.persistence.messaging;

import static com.uxplima.uxmessentials.persistence.jooq.tables.Mail.MAIL;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.messaging.domain.MailId;
import com.uxplima.uxmessentials.messaging.domain.MailItem;
import com.uxplima.uxmessentials.messaging.domain.MailSender;
import com.uxplima.uxmessentials.messaging.domain.MessageBody;
import com.uxplima.uxmessentials.persistence.jooq.tables.records.MailRecord;
import com.uxplima.uxmessentials.persistence.runtime.ColumnFit;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jooq.Record;

final class MailRows {

    private static final short READ = 1;
    private static final short UNREAD = 0;

    private MailRows() {}

    static MailItem toItem(Record row, PlayerRef recipient) {
        MailSender sender = MailSender.stored(
                Optional.ofNullable(row.get(MAIL.SENDER)).map(UUID::fromString), row.get(MAIL.SENDER_NAME));
        return new MailItem(
                MailId.of(row.get(MAIL.ID)),
                recipient,
                sender,
                MessageBody.of(row.get(MAIL.BODY)),
                Instant.ofEpochMilli(row.get(MAIL.SENT_AT)),
                row.get(MAIL.IS_READ) == READ);
    }

    static void apply(MailRecord record, MailItem item, long assignedId) {
        record.setId(assignedId)
                .setRecipient(item.recipient().uuid().toString())
                .setSender(item.sender().uuid().map(UUID::toString).orElse(null))
                .setSenderName(ColumnFit.name(MAIL.SENDER_NAME, item.sender().name()))
                .setBody(item.body().value())
                .setSentAt(item.sentAt().toEpochMilli())
                .setIsRead(item.read() ? READ : UNREAD);
    }
}
