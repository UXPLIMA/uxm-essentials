package com.uxplima.uxmessentials.messaging.adapter.outbound.api;

import java.util.Objects;

import com.uxplima.uxmessentials.messaging.adapter.MessagingServices;
import com.uxplima.uxmessentials.messaging.application.SendMail;
import com.uxplima.uxmessentials.messaging.application.SendMessage;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record MessagingApiWrites(SendMessage message, SendMail mail) {

    public MessagingApiWrites {
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(mail, "mail");
    }

    public static MessagingApiWrites of(MessagingServices services) {
        Objects.requireNonNull(services, "services");
        return new MessagingApiWrites(services.sendMessage(), services.sendMail());
    }
}
