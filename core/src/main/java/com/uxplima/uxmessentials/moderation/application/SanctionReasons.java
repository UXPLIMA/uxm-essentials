package com.uxplima.uxmessentials.moderation.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class SanctionReasons {

    public static final int MAX_REASON = 256;

    public static final PlayerRef NO_READER = PlayerRef.system("server");

    private SanctionReasons() {}

    public static Optional<String> read(
            Messages messages, PlayerRef reader, Optional<String> text, Optional<DrawnReason> drawn) {
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(reader, "reader");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(drawn, "drawn");
        return drawn.map(reason -> capped(messages.resolve(reader, reason.line(), reason.args())))
                .or(() -> text);
    }

    public static String shown(
            Messages messages, PlayerRef reader, Optional<String> text, Optional<DrawnReason> drawn) {
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(reader, "reader");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(drawn, "drawn");
        return drawn.map(reason -> TrustedMarkup.of(capped(messages.resolve(reader, reason.line(), reason.args()))))
                .or(() -> text.filter(typed -> !typed.isBlank()))
                .orElseGet(() -> none(messages, reader));
    }

    public static String none(Messages messages, PlayerRef reader) {
        return TrustedMarkup.of(messages.resolve(reader, ModerationMessageKey.MOD_REASON_NONE, Map.of()));
    }

    public static String capped(String reason) {
        Objects.requireNonNull(reason, "reason");
        if (reason.length() <= MAX_REASON) {
            return reason;
        }
        int end = Character.isHighSurrogate(reason.charAt(MAX_REASON - 1)) ? MAX_REASON - 1 : MAX_REASON;
        return reason.substring(0, end);
    }
}
