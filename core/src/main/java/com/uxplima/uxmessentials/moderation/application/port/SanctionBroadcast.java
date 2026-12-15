package com.uxplima.uxmessentials.moderation.application.port;

import java.util.Map;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public interface SanctionBroadcast {

    String PERMANENT = "\u0000permanent";

    SanctionBroadcast NONE = (key, placeholders) -> {};

    void announce(MessageKey key, Map<String, String> placeholders);

    default void announce(MessageKey key, Map<String, String> placeholders, Optional<DrawnReason> drawn) {
        announce(key, placeholders);
    }
}
