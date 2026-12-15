package com.uxplima.uxmessentials.playerwarps.application.port;

import com.uxplima.uxmessentials.playerwarps.domain.RewardSpec;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface RatingRewardGranter {

    void grant(PlayerRef subject, RewardSpec spec);
}
