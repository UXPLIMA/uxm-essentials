package com.uxplima.uxmessentials.playerwarps.application.port;

import java.util.List;
import java.util.UUID;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;

public interface WarpFavouriteStore {

    void add(UUID player, PlayerWarpId warp);

    void remove(UUID player, PlayerWarpId warp);

    boolean contains(UUID player, PlayerWarpId warp);

    List<PlayerWarpId> listFor(UUID player);
}
