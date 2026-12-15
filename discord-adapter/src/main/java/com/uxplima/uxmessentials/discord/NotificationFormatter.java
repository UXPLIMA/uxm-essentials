package com.uxplima.uxmessentials.discord;

import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;

import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;

public final class NotificationFormatter {

    private NotificationFormatter() {}

    public static Optional<Notification> format(AuditNotice notice) {
        if (notice.fromBridge()) {
            return Optional.empty();
        }
        String line = TrustedMarkup.strip(render(notice));
        return Optional.of(
                switch (notice.category()) {
                    case AUDIT -> Notification.audit(line);
                    case ECONOMY -> Notification.economy(line, notice.amount().orElse(0L));
                });
    }

    private static String render(AuditNotice notice) {
        StringJoiner line = new StringJoiner(" ");
        line.add("event=" + notice.event());
        line.add("actor=" + notice.actor());
        notice.target().ifPresent(target -> line.add("target=" + target));
        for (Map.Entry<String, String> field : notice.fields().entrySet()) {
            line.add(field.getKey() + "=" + field.getValue());
        }
        return line.toString();
    }
}
