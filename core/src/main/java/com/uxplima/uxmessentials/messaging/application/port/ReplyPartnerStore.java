package com.uxplima.uxmessentials.messaging.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.messaging.domain.LastConversation;

public interface ReplyPartnerStore {

    Optional<LastConversation> load(UUID owner);

    void save(UUID owner, LastConversation conversation);
}
