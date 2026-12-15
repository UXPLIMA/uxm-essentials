package com.uxplima.uxmessentials.playerwarps.application.port;

import java.util.Map;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public interface RentMailer {

    void mail(PlayerRef owner, MessageKey key, Map<String, String> placeholders);
}
