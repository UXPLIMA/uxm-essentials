package com.uxplima.uxmessentials.vote.application.port;

import java.util.Collection;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface VoteAudience {

    Collection<PlayerRef> online();
}
