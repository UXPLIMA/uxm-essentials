package com.uxplima.uxmessentials.playerwarps.application.port;

import java.util.List;
import java.util.UUID;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;

public interface WarpWhitelistStore {

    void add(PlayerWarpId warp, UUID player);

    void remove(PlayerWarpId warp, UUID player);

    boolean contains(PlayerWarpId warp, UUID player);

    List<UUID> list(PlayerWarpId warp);
}
