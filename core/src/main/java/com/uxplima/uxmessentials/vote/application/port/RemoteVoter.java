package com.uxplima.uxmessentials.vote.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface RemoteVoter {

    RemoteVoter NONE = (voter, serviceName) -> {};

    void rewardsQueued(PlayerRef voter, String serviceName);
}
