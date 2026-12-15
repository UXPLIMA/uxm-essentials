package com.uxplima.uxmessentials.playerwarps.application.port;

import java.time.Instant;
import java.util.UUID;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;

public interface WarpRatingRewardStore {

    boolean hasAwarded(UUID subject, PlayerWarpId warp, String rewardId);

    void record(UUID subject, PlayerWarpId warp, String rewardId, String kind, Instant at);
}
