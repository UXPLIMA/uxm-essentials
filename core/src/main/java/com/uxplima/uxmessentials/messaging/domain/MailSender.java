package com.uxplima.uxmessentials.messaging.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record MailSender(Optional<UUID> uuid, String name) {

    public MailSender {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(name, "name");
    }

    public static MailSender player(PlayerRef sender) {
        Objects.requireNonNull(sender, "sender");
        return new MailSender(Optional.of(sender.uuid()), sender.name());
    }

    public static MailSender system(String name) {
        return new MailSender(Optional.empty(), Objects.requireNonNull(name, "name"));
    }

    public static MailSender stored(Optional<UUID> uuid, String name) {
        return new MailSender(uuid, name);
    }

    public boolean isPlayer() {
        return uuid.isPresent();
    }
}
