package com.uxplima.uxmessentials.messaging.application;

import java.util.Optional;

import com.uxplima.uxmessentials.messaging.application.port.MuteAnswer;
import com.uxplima.uxmessentials.messaging.domain.MessagingError;

final class MuteRefusal {

    private MuteRefusal() {}

    static Optional<MessagingError> of(MuteAnswer answer) {
        return switch (answer) {
            case NOT_MUTED -> Optional.empty();
            case MUTED -> Optional.of(MessagingError.SENDER_MUTED);
            case UNKNOWN -> Optional.of(MessagingError.MUTE_UNCHECKED);
        };
    }
}
