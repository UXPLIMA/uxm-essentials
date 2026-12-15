package com.uxplima.uxmessentials.messaging.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.messaging.domain.LastConversation;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ConversationStore {

    void remember(PlayerRef owner, LastConversation conversation);

    Optional<LastConversation> latest(PlayerRef owner);

    void forget(PlayerRef owner);
}
