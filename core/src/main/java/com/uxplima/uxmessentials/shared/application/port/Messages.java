package com.uxplima.uxmessentials.shared.application.port;

import java.util.Map;

import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public interface Messages {

    String resolve(PlayerRef viewer, MessageKey key, Map<String, String> placeholders);

    default String fragment(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        return TrustedMarkup.of(resolve(viewer, key, placeholders));
    }

    default String resolveAsWritten(PlayerRef viewer, MessageKey key, Map<String, String> arguments) {
        return resolve(viewer, key, arguments);
    }
}
