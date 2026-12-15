package com.uxplima.uxmessentials.playerwarps.application.port;

import java.time.Instant;
import java.util.UUID;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.RatingTally;

public interface WarpRatingStore {

    void put(PlayerWarpId warp, UUID player, int stars, Instant at);

    RatingTally tally(PlayerWarpId warp);

    double globalMean();
}
