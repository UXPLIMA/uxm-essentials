package com.uxplima.uxmessentials.vote.application.port;

import java.util.Map;
import java.util.Set;

import com.uxplima.uxmessentials.shared.display.BroadcastChannel;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public interface VoteBroadcaster {

    void broadcast(MessageKey key, Map<String, String> placeholders, Set<BroadcastChannel> channels);
}
